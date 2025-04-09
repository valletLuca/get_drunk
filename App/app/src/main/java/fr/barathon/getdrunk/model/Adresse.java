/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;
@Entity
public class Adresse {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String pays;
    public String region;
    public String ville;
    public int codePostal;
    public String rue;
    public int numero;
}
