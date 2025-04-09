/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.model;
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
    public String image_url;
    public String nom;

    public float note;
    public String horaireOuverture;
    public String url;
}
