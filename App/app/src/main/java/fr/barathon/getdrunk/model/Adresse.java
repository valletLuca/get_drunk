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
