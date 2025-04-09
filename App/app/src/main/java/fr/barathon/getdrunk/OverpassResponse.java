/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk;

import java.util.List;

public class OverpassResponse {
    public List<Element> elements;

    public static class Element {
        public long id;
        public double lat;
        public double lon;
        public Tags tags;

        public static class Tags {
            public String amenity;
            public String name;
        }
    }
}
