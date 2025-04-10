/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.model;
import android.graphics.Bitmap;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;
@Entity(
        foreignKeys = @ForeignKey(
                entity = Adresse.class,
                parentColumns = "id",
                childColumns = "adresseID",
                onDelete = ForeignKey.CASCADE // ou RESTRICT / SET_NULL / NO_ACTION
        )
)
public class Bar {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int adresseID;
    public byte[] image;
    public String nom;
    public Float note; // Pas encore rempli
    public String horaireOuverture; // Pas encore rempli
    public String image_url;

    public Object getName() {
        return nom;
    }
}
