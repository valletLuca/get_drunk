package fr.barathon.getdrunk.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import fr.barathon.getdrunk.model.Historique;

@Dao
public interface HistoriqueDAO {
    @Insert
    void insert(Historique historique);

    @Delete
    void delete(Historique historique);

    @Query("SELECT * FROM Historique")
    List<Historique> getAllHistoriques();

    @Query("SELECT * FROM Historique WHERE id = :id")
    Historique getHistoriqueById(int id);

    @Query("DELETE FROM Historique")
    void deleteAllHistoriques();
}
