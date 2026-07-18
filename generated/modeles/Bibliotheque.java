package modeles;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import java.util.List;
import java.util.ArrayList;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.DocumentBuilder;
import runtime.XmlWriter;

/**
 * Classe générée AUTOMATIQUEMENT par XsdToJavaGenerator
 * à partir de l'élément XSD <bibliotheque>.
 * ne pas modif manuellement
 */
public class Bibliotheque {

    private List<Livre> livres = new ArrayList<>();

    public List<Livre> getLivres() {
        return livres;
    }

    /**
     * Construction du noeud XML correspondant.
     */
    public Element toXml(Document document) {
        Element element = document.createElement("bibliotheque");
        for (Livre item : livres) {
            element.appendChild(item.toXml(document));
        }
        return element;
    }

    public void save(String cheminFichier) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.newDocument();
        Element racine = this.toXml(document);
        document.appendChild(racine);
        XmlWriter.ecrireFichier(document, cheminFichier);
    }
}
