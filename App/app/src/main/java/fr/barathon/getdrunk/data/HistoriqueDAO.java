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

import fr.barathon.getdrunk.model.Historique;

@Dao
public interface HistoriqueDAO {
    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    long insert(Historique historique);

    @Delete
    void delete(Historique historique);

    @Query("SELECT * FROM Historique")
    List<Historique> getAllHistoriques();

    @Query("SELECT * FROM Historique WHERE id = :id")
    Historique getHistoriqueById(int id);

    @Query("DELETE FROM Historique")
    void deleteAllHistoriques();
}
