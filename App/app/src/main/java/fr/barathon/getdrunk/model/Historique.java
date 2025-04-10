/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.model;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import java.sql.Date;
import java.sql.Timestamp;

@Entity(
        foreignKeys = @ForeignKey(
                entity = Bar.class,
                parentColumns = "id",
                childColumns = "barID",
                onDelete = ForeignKey.CASCADE // ou RESTRICT / SET_NULL / NO_ACTION
        )
)
public class Historique {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public int barID;
    public Timestamp date;
}
