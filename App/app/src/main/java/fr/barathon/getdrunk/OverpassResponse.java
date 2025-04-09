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
