package fr.barathon.getdrunk;

import java.util.List;

public class OverpassResponse {
    public List<Element> elements;

    public static class Element {
        public String type;
        public long id;
        public double lat;
        public double lon;
        public String amenity;
        public String name;  // Nom de l'endroit, comme un bar
    }
}
