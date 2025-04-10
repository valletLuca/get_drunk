/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.roulette;

import android.content.Context;
import android.util.Log;

import androidx.room.Room;

import fr.barathon.getdrunk.data.AppDatabase;
import fr.barathon.getdrunk.data.Converters;
import fr.barathon.getdrunk.model.Adresse;
import fr.barathon.getdrunk.model.Bar;
import fr.barathon.getdrunk.model.Historique;

import java.util.List;

/**
 * Classe utilitaire qui gère les opérations de base de données pour les bars
 */
public class BarDatabaseHelper {
    private static final String TAG = "BarDatabaseHelper";
    private static final String DATABASE_NAME = "barathon_database";

    private final Context context;
    private AppDatabase database;

    public BarDatabaseHelper(Context context) {
        this.context = context;
    }

    /**
     * Retourne une instance de la base de données
     */
    public AppDatabase getDatabase() {
        if (database == null) {
            database = Room.databaseBuilder(
                    context,
                    AppDatabase.class,
                    DATABASE_NAME)
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build();
        }
        return database;
    }

    /**
     * Sauvegarde les bars dans la base de données
     */
    public void saveBars(List<BarData> barDataList) {
        Log.d(TAG, "Début saveDatabase()");
        AppDatabase appDatabase = getDatabase();

        // Vérifier si la BDD est accessible
        int barCount = appDatabase.barDao().getAllBars().size();
        Log.d(TAG, "Bars existants: " + barCount);

        // Sauvegarder chaque bar de la liste
        for (BarData barData : barDataList) {
            saveBarToDatabase(appDatabase, barData);
        }
    }

    /**
     * Sauvegarde l'historique de la sélection
     */
    public void saveHistorique(int selectedIndex, List<BarData> barDataList) {
        if (selectedIndex < 0)
            return;

        AppDatabase appDatabase = getDatabase();

        // Vérifier si la BDD est accessible
        int historiqueCount = appDatabase.historiqueDao().getAllHistoriques().size();
        Log.d(TAG, "Historiques existants: " + historiqueCount);

        // Déterminer quel bar a été sélectionné
        int actualBarIndex = selectedIndex % barDataList.size();
        String barName = barDataList.get(actualBarIndex).getName();

        // Chercher l'ID de ce bar dans la base de données
        Bar selectedBar = appDatabase.barDao().findByName(barName);

        if (selectedBar != null) {
            // Créer et insérer l'entrée d'historique
            Historique historique = new Historique();
            historique.barID = selectedBar.id;
            historique.date = new java.sql.Timestamp(System.currentTimeMillis());

            appDatabase.historiqueDao().insert(historique);
            Log.d(TAG, "Historique ajouté pour le bar: " + barName);
        } else {
            Log.d(TAG, "Bar non trouvé dans la base de données: " + barName);
        }
    }

    /**
     * Cherche un bar dans la base de données par nom et ville
     */
    public Bar findBarByNameAndCity(String name, String city) {
        return getDatabase().barDao().findByNameAndCity(name, city);
    }

    /**
     * Sauvegarde un bar spécifique dans la base de données
     */
    private void saveBarToDatabase(AppDatabase appDatabase, BarData barData) {
        // Vérifier la validité des données
        if (barData.houseNumber == null || barData.postcode == null) {
            Log.d(TAG, "Données d'adresse incomplètes pour le bar: " + barData.name);
            return;
        }

        try {
            // Gérer l'adresse
            long adresseId = getOrCreateAddress(appDatabase, barData);

            // Vérifier si le bar existe déjà
            Bar existingBar = appDatabase.barDao().findByNameAndAddress(barData.name, (int) adresseId);
            if (existingBar != null) {
                Log.d(TAG, "Bar existant trouvé: " + existingBar.nom);
                return; // Passer au bar suivant
            }

            // Créer et sauvegarder un nouveau bar
            createAndSaveNewBar(appDatabase, barData, adresseId);

        } catch (NumberFormatException e) {
            Log.e(TAG, "Erreur lors de la conversion de numéro ou code postal: " + e.getMessage());
        } catch (Exception e) {
            Log.e(TAG, "Erreur lors de la sauvegarde du bar: " + e.getMessage());
        }
    }

    /**
     * Récupère ou crée une adresse dans la base de données
     */
    private long getOrCreateAddress(AppDatabase appDatabase, BarData barData) {
        // Convertir les chaînes en nombres
        int houseNumber, postcode;
        try {
            houseNumber = Integer.parseInt(barData.houseNumber);
            postcode = Integer.parseInt(barData.postcode);
        } catch (NumberFormatException e) {
            Log.e(TAG, "Format incorrect pour numéro ou code postal: " + e.getMessage());
            houseNumber = 0;
            postcode = 0;
        }

        // Rechercher une adresse existante
        Adresse existingAdresse = appDatabase.adresseDao().findByAttributes(
                barData.city, barData.street, houseNumber, postcode, barData.country);

        if (existingAdresse != null) {
            Log.d(TAG, "Adresse existante trouvée: " + existingAdresse.id);
            return existingAdresse.id;
        }

        // Créer une nouvelle adresse
        Adresse adresse = new Adresse();
        adresse.ville = barData.city;
        adresse.codePostal = postcode;
        adresse.rue = barData.street;
        adresse.numero = houseNumber;
        adresse.pays = barData.country;

        // Insérer l'adresse et récupérer son ID
        long adresseId = appDatabase.adresseDao().insert(adresse);
        Log.d(TAG, "Nouvelle adresse insérée: " + adresseId);

        return adresseId;
    }

    /**
     * Crée et sauvegarde un nouveau bar
     */
    private void createAndSaveNewBar(AppDatabase appDatabase, BarData barData, long adresseId) {
        Bar bar = new Bar();
        bar.nom = barData.name;
        bar.adresseID = (int) adresseId;

        // Sauvegarder l'image si disponible
        if (barData.getImage() != null) {
            bar.image = Converters.fromBitmap(barData.getImage());
            bar.image_url = barData.getImageUrl();
        }

        // Insérer le bar
        appDatabase.barDao().insert(bar);
        Log.d(TAG, "Nouveau bar inséré: " + bar.nom);
    }

    /**
     * Réinitialise la base de données (utilité pour le développement)
     */
    public void resetDatabase() {
        Log.d(TAG, "Début de la réinitialisation de la base de données");

        try {
            AppDatabase appDatabase = getDatabase();

            // Ordre important : d'abord les tables qui ont des clés étrangères
            Log.d(TAG, "Suppression des bars...");
            appDatabase.barDao().deleteAllBars();

            Log.d(TAG, "Suppression des adresses...");
            appDatabase.adresseDao().deleteAllAdresses();

            Log.d(TAG, "Suppression de l'historique...");
            appDatabase.historiqueDao().deleteAllHistoriques();

            // Vérifier que la base est vide
            int barCount = appDatabase.barDao().getAllBars().size();
            int adresseCount = appDatabase.adresseDao().getAllAdresses().size();

            Log.d(TAG, "Réinitialisation terminée. Bars: " + barCount + ", Adresses: " + adresseCount);
        } catch (Exception e) {
            Log.e(TAG, "Erreur lors de la réinitialisation: " + e.getMessage(), e);
        }
    }
}