/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.data;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import fr.barathon.getdrunk.model.Adresse;
import fr.barathon.getdrunk.model.Bar;
import fr.barathon.getdrunk.model.Historique;

@Database(entities = {Bar.class, Adresse.class, Historique.class}, version = 1)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {
    public abstract BarDAO barDao();
    public abstract AdresseDAO adresseDao();
    public abstract HistoriqueDAO historiqueDao();
}
