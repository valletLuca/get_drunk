/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Delete;

import java.util.List;

import fr.barathon.getdrunk.model.Bar;

@Dao
public interface BarDAO {
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    long insert(Bar bar);

    @Delete
    void delete(Bar bar);

    @Query("SELECT * FROM Bar")
    List<Bar> getAllBars();

    @Query("SELECT * FROM Bar WHERE id = :id")
    Bar getBarById(int id);

    @Query("SELECT * FROM Bar WHERE nom = :nom AND adresseID = :adresseID LIMIT 1")
    Bar findByNameAndAddress(String nom, int adresseID);


    @Query("SELECT * FROM Bar WHERE nom = :nom AND adresseID = (select adresseID from Adresse where ville = :ville LIMIT 1) LIMIT 1")
    Bar findByNameAndCity(String nom, String ville);
    @Query("DELETE FROM Bar")
    void deleteAllBars();

    @Query("SELECT * FROM bar WHERE nom = :nom LIMIT 1")
    Bar findByName(String nom);

    @Query("SELECT * FROM bar WHERE id = :id LIMIT 1")
    Bar findById(int id);

}
