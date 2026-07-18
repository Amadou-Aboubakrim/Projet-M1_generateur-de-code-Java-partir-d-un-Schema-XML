package modeles;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import java.util.List;
import java.util.ArrayList;

/**
 * Classe générée AUTOMATIQUEMENT par XsdToJavaGenerator
 * à partir de l'élément XSD <livre>.
 * ne pas modif manuellement
 */
public class Livre {

    private String titre;
    private String auteur;
    private String editeur;

    public String getTitre() {
        return titre;
    }

    public void setTitre(String valeur) {
        this.titre = valeur;
    }

    public String getAuteur() {
        return auteur;
    }

    public void setAuteur(String valeur) {
        this.auteur = valeur;
    }

    public String getEditeur() {
        return editeur;
    }

    public void setEditeur(String valeur) {
        this.editeur = valeur;
    }

    /**
     * Construction du noeud XML correspondant.
     */
    public Element toXml(Document document) {
        Element element = document.createElement("livre");
        if (titre != null) {
            Element baliseTitre = document.createElement("titre");
            baliseTitre.setTextContent(String.valueOf(titre));
            element.appendChild(baliseTitre);
        }
        if (auteur != null) {
            Element baliseAuteur = document.createElement("auteur");
            baliseAuteur.setTextContent(String.valueOf(auteur));
            element.appendChild(baliseAuteur);
        }
        if (editeur != null) {
            Element baliseEditeur = document.createElement("editeur");
            baliseEditeur.setTextContent(String.valueOf(editeur));
            element.appendChild(baliseEditeur);
        }
        return element;
    }
}
