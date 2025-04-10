/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.data;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import java.util.List;

import fr.barathon.getdrunk.model.Historique;
import fr.barathon.getdrunk.ui.historique.HistoriqueWithBar;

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

    @Query("SELECT * FROM Historique h INNER JOIN Bar b ON h.barID = b.id ORDER BY h.date DESC")
    List<HistoriqueWithBar> getAllHistoriquesWithBars();

    // Alternative avec @Transaction et @Relation
    @Transaction
    @Query("SELECT * FROM Historique ORDER BY date DESC")
    List<HistoriqueWithBar> getHistoriquesWithBars();

}
