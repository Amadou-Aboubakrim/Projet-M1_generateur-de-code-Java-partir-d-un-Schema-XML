package generator;

import org.w3c.dom.*;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.FileWriter;
import java.util.*;


public class XsdToJavaGenerator {

    static class FieldDef {
        String nomXml;      
        String nomJava;     
        String typeJava;    
        boolean estListe;  
        boolean estComplexe;
    }
     
    static class ElementDef {
        String nom;                 
        String nomClasse;           
        List<FieldDef> champs = new ArrayList<>();
        boolean estReference = false; 
    }

    /** Mapping de types XSD vers des types Java. */
    private static String mapTypeXsdVersJava(String typeXsd) {
        if (typeXsd == null) return "String";
        String t = typeXsd.contains(":") ? typeXsd.substring(typeXsd.indexOf(':') + 1) : typeXsd;
        switch (t) {
            case "string":       return "String";
            case "int":
            case "integer":      return "Integer";
            case "boolean":      return "Boolean";
            case "decimal":
            case "double":
            case "float":        return "Double";
            case "date":
            case "dateTime":     return "String"; 
            default:              return "String";
        }
    }

    private static String capitaliser(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private final Map<String, ElementDef> classesGenerees = new LinkedHashMap<>();
    private final Map<String, String> typesSimples = new LinkedHashMap<>();

    //lecture du fichier XSD
    public void genererDepuisXsd(String cheminXsd, String dossierSortie, String nomPackage) throws Exception {
        DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
        DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
        Document doc = dBuilder.parse(new File(cheminXsd));
        doc.getDocumentElement().normalize();

        Element racineXsd = doc.getDocumentElement(); 

        //: repérer les éléments de premier niveau
        NodeList enfants = racineXsd.getChildNodes();
        List<Element> elementsRacine = new ArrayList<>();
        for (int i = 0; i < enfants.getLength(); i++) {
            Node n = enfants.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && localName(n).equals("element")) {
                elementsRacine.add((Element) n);
            }
        }

        for (Element el : elementsRacine) {
            String nom = el.getAttribute("name");
            Element complexType = getEnfantDirect(el, "complexType");
            if (complexType != null) {
                ElementDef def = new ElementDef();
                def.nom = nom;
                def.nomClasse = capitaliser(nom);
                classesGenerees.put(nom, def);
            } else {
                String typeXsd = el.getAttribute("type");
                typesSimples.put(nom, mapTypeXsdVersJava(typeXsd));
            }
        }

        // : analyse de xs:sequence de chaque element complex
        for (Element el : elementsRacine) {
            String nom = el.getAttribute("name");
            ElementDef def = classesGenerees.get(nom);
            if (def == null) continue; 

            Element complexType = getEnfantDirect(el, "complexType");
            Element sequence = getEnfantDirect(complexType, "sequence");
            if (sequence == null) continue; 

            NodeList seqEnfants = sequence.getChildNodes();
            for (int i = 0; i < seqEnfants.getLength(); i++) {
                Node n = seqEnfants.item(i);
                if (n.getNodeType() != Node.ELEMENT_NODE || !localName(n).equals("element")) continue;
                Element elChamp = (Element) n;

                String ref = elChamp.getAttribute("ref");
                String nomCible = !ref.isEmpty() ? ref : elChamp.getAttribute("name");
                String maxOccurs = elChamp.getAttribute("maxOccurs");
                boolean estListe = "unbounded".equals(maxOccurs) || (!maxOccurs.isEmpty() && estNombreSuperieurA1(maxOccurs));

                FieldDef champ = new FieldDef();
                champ.nomXml = nomCible;
                champ.nomJava = nomCible;
                champ.estListe = estListe;

                if (classesGenerees.containsKey(nomCible)) {
                    classesGenerees.get(nomCible).estReference = true;
                    champ.estComplexe = true;
                    champ.typeJava = classesGenerees.get(nomCible).nomClasse;
                } else if (typesSimples.containsKey(nomCible)) {
                    champ.estComplexe = false;
                    champ.typeJava = typesSimples.get(nomCible);
                } else {
                    champ.estComplexe = false;
                    champ.typeJava = mapTypeXsdVersJava(elChamp.getAttribute("type"));
                }
                def.champs.add(champ);
            }
        }

        // 3 : déterminer les éléments racines
        List<ElementDef> racines = new ArrayList<>();
        for (ElementDef def : classesGenerees.values()) {
            if (!def.estReference) racines.add(def);
        }

        //4 : génération des fichiers .java
        File dossier = new File(dossierSortie);
        dossier.mkdirs();
        for (ElementDef def : classesGenerees.values()) {
            boolean estRacine = racines.contains(def);
            String code = genererCodeClasse(def, nomPackage, estRacine);
            File fichierJava = new File(dossier, def.nomClasse + ".java");
            try (FileWriter fw = new FileWriter(fichierJava)) {
                fw.write(code);
            }
            System.out.println("Génération : " + fichierJava.getPath()
                    + (estRacine ? "  (classe racine -> possède save())" : ""));
        }
    }

    private boolean estNombreSuperieurA1(String s) {
        try { return Integer.parseInt(s) > 1; } catch (NumberFormatException e) { return false; }
    }

    private Element getEnfantDirect(Node parent, String nomLocal) {
        if (parent == null) return null;
        NodeList enfants = parent.getChildNodes();
        for (int i = 0; i < enfants.getLength(); i++) {
            Node n = enfants.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && localName(n).equals(nomLocal)) {
                return (Element) n;
            }
        }
        return null;
    }

    /** Enlève le préfixe d'espace de nom (ex: "xs:element" -> "element"). */
    private String localName(Node n) {
        String ln = n.getLocalName();
        if (ln != null) return ln;
        String nn = n.getNodeName();
        return nn.contains(":") ? nn.substring(nn.indexOf(':') + 1) : nn;
    }

    private String genererCodeClasse(ElementDef def, String nomPackage, boolean estRacine) {
        StringBuilder sb = new StringBuilder();

        sb.append("package ").append(nomPackage).append(";\n\n");
        sb.append("import org.w3c.dom.Document;\n");
        sb.append("import org.w3c.dom.Element;\n");
        sb.append("import java.util.List;\n");
        sb.append("import java.util.ArrayList;\n");
        if (estRacine) {
            sb.append("import javax.xml.parsers.DocumentBuilderFactory;\n");
            sb.append("import javax.xml.parsers.DocumentBuilder;\n");
            sb.append("import runtime.XmlWriter;\n");
        }
        sb.append("\n");

        sb.append("/**\n");
        sb.append(" * Classe générée AUTOMATIQUEMENT par XsdToJavaGenerator\n");
        sb.append(" * à partir de l'élément XSD <").append(def.nom).append(">.\n");
        sb.append(" * ne pas modif manuellement\n");
        sb.append(" */\n");
        sb.append("public class ").append(def.nomClasse).append(" {\n\n");

        // --- champs ---
        for (FieldDef c : def.champs) {
            if (c.estListe) {
                sb.append("    private List<").append(c.typeJava).append("> ")
                  .append(c.nomJava).append("s = new ArrayList<>();\n");
            } else {
                sb.append("    private ").append(c.typeJava).append(" ")
                  .append(c.nomJava).append(";\n");
            }
        }
        sb.append("\n");

        // --- getters/setters ---
        for (FieldDef c : def.champs) {
            String nomMethode = capitaliser(c.nomJava);
            if (c.estListe) {
                sb.append("    public List<").append(c.typeJava).append("> get").append(nomMethode).append("s() {\n");
                sb.append("        return ").append(c.nomJava).append("s;\n");
                sb.append("    }\n\n");
            } else {
                sb.append("    public ").append(c.typeJava).append(" get").append(nomMethode).append("() {\n");
                sb.append("        return ").append(c.nomJava).append(";\n");
                sb.append("    }\n\n");
                sb.append("    public void set").append(nomMethode).append("(").append(c.typeJava).append(" valeur) {\n");
                sb.append("        this.").append(c.nomJava).append(" = valeur;\n");
                sb.append("    }\n\n");
            }
        }

        // Construction noeud DOM correspondant à cet objet ---
        sb.append("    /**\n");
        sb.append("     * Construction du noeud XML correspondant.\n");
        sb.append("     */\n");
        sb.append("    public Element toXml(Document document) {\n");
        sb.append("        Element element = document.createElement(\"").append(def.nom).append("\");\n");
        for (FieldDef c : def.champs) {
            if (c.estListe) {
                sb.append("        for (").append(c.typeJava).append(" item : ").append(c.nomJava).append("s) {\n");
                sb.append("            element.appendChild(item.toXml(document));\n");
                sb.append("        }\n");
            } else if (c.estComplexe) {
                sb.append("        if (").append(c.nomJava).append(" != null) {\n");
                sb.append("            element.appendChild(").append(c.nomJava).append(".toXml(document));\n");
                sb.append("        }\n");
            } else {
                sb.append("        if (").append(c.nomJava).append(" != null) {\n");
                sb.append("            Element balise").append(capitaliser(c.nomJava)).append(" = document.createElement(\"").append(c.nomXml).append("\");\n");
                sb.append("            balise").append(capitaliser(c.nomJava)).append(".setTextContent(String.valueOf(").append(c.nomJava).append("));\n");
                sb.append("            element.appendChild(balise").append(capitaliser(c.nomJava)).append(");\n");
                sb.append("        }\n");
            }
        }
        sb.append("        return element;\n");
        sb.append("    }\n");

        // --- save() ---
        if (estRacine) {
            sb.append("\n");
            sb.append("    public void save(String cheminFichier) throws Exception {\n");
            sb.append("        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();\n");
            sb.append("        DocumentBuilder builder = factory.newDocumentBuilder();\n");
            sb.append("        Document document = builder.newDocument();\n");
            sb.append("        Element racine = this.toXml(document);\n");
            sb.append("        document.appendChild(racine);\n");
            sb.append("        XmlWriter.ecrireFichier(document, cheminFichier);\n");
            sb.append("    }\n");
        }

        sb.append("}\n");
        return sb.toString();
    }

    /**
     main()
     */
    public static void main(String[] args) throws Exception {
        String cheminXsd    = args.length > 0 ? args[0] : "xsd/bibliotheque.xsd";
        String dossierSortie = args.length > 1 ? args[1] : "generated";
        String nomPackage    = args.length > 2 ? args[2] : "modeles";

        System.out.println("=== Génération des classes Java à partir de " + cheminXsd + " ===");
        new XsdToJavaGenerator().genererDepuisXsd(cheminXsd, dossierSortie, nomPackage);
        System.out.println("=== Terminé. Fichiers écrits dans le dossier : " + dossierSortie + " ===");
    }
}
