package fr.barathon.getdrunk.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import fr.barathon.getdrunk.model.Adresse;
@Dao
public interface AdresseDAO {
    @Insert
    void insert(Adresse adresse);

    @Delete
    void delete(Adresse adresse);

    @Query("SELECT * FROM Adresse")
    List<Adresse> getAllAdresses();

    @Query("SELECT * FROM Adresse WHERE id = :id")
    Adresse getAdresseById(int id);

    @Query("DELETE FROM Adresse")
    void deleteAllAdresses();
}
