package fr.barathon.getdrunk.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Delete;

import java.util.List;

import fr.barathon.getdrunk.model.Bar;

@Dao
public interface BarDAO {
    @Insert
    void insert(Bar bar);

    @Delete
    void delete(Bar bar);

    @Query("SELECT * FROM Bar")
    List<Bar> getAllBars();

    @Query("SELECT * FROM Bar WHERE id = :id")
    Bar getBarById(int id);

    @Query("DELETE FROM Bar")
    void deleteAllBars();
}

