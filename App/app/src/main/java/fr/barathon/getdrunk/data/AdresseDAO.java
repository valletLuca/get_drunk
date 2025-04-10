/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import fr.barathon.getdrunk.model.Adresse;
@Dao
public interface AdresseDAO {
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    long insert(Adresse adresse);

    @Delete
    void delete(Adresse adresse);

    @Query("SELECT * FROM Adresse")
    List<Adresse> getAllAdresses();

    @Query("SELECT * FROM Adresse WHERE id = :id")
    Adresse getAdresseById(int id);

    @Query("SELECT * FROM Adresse WHERE ville = :ville AND rue = :rue AND numero = :numero AND codePostal = :codePostal AND pays = :pays LIMIT 1")
    Adresse findByAttributes(String ville, String rue, int numero, int codePostal, String pays);

    @Query("DELETE FROM Adresse")
    void deleteAllAdresses();
}
