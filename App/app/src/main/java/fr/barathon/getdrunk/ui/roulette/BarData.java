/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.roulette;

import android.graphics.Bitmap;

/**
 * Classe utilitaire pour stocker les données des bars
 */
public class BarData {
    // Propriétés de base
    String name;
    String distance;
    String address;

    // Image
    private Bitmap image;
    private String imageUrl;

    // Composants d'adresse
    String city;
    String houseNumber;
    String postcode;
    String street;
    String country;

    /**
     * Constructeur simplifié
     */
    public BarData(String name, String distance) {
        this(name, distance, "");
    }

    /**
     * Constructeur avec adresse complète
     */
    public BarData(String name, String distance, String address, String city, String houseNumber, String postcode,
            String street, String country) {
        this.name = name;
        this.distance = distance;
        this.address = address;
        this.city = city;
        this.houseNumber = houseNumber;
        this.postcode = postcode;
        this.street = street;
        this.image = null;
        this.imageUrl = null;
        this.country = country;
    }

    /**
     * Constructeur avec adresse simple
     */
    public BarData(String name, String distance, String address) {
        this.name = name;
        this.distance = distance;
        this.address = address;
        this.image = null;
        this.imageUrl = null;
    }

    // Getters et setters
    public String getName() {
        return name;
    }

    public String getDistance() {
        return distance;
    }

    public String getAddress() {
        return address;
    }

    public Bitmap getImage() {
        return image;
    }

    public void setImage(Bitmap image) {
        this.image = image;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}