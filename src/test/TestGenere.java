package test;

import modeles.Bibliotheque;
import modeles.Livre;


public class TestGenere {

    public static void main(String[] args) throws Exception {

        
        Livre livre1 = new Livre();
        livre1.setTitre("titre 1");
        livre1.setAuteur("auteur 1");
        livre1.setEditeur("editeur 1");

  
        Livre livre2 = new Livre();
        livre2.setTitre("titre 2");
        livre2.setAuteur("auteur 2");
        livre2.setEditeur("editeur 2");

       
        Livre livre3 = new Livre();
        livre3.setTitre("titre 3");
        livre3.setAuteur("auteur 3");
        livre3.setEditeur("editeur 3");

      
        Bibliotheque biblio = new Bibliotheque();
        biblio.getLivres().add(livre1);
        biblio.getLivres().add(livre2);
        biblio.getLivres().add(livre3);

        // --- Sérialisation : Java -> XML ----------------------------------
        biblio.save("biblio_genere.xml");

        System.out.println(" Le Fichier biblio_genere.xml généré .");
    }
}
