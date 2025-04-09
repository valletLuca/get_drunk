/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.historique;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class HistoriqueViewModel extends ViewModel {

    private final MutableLiveData<String> mText;

    public HistoriqueViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("This is dashboard fragment");
    }

    public LiveData<String> getText() {
        return mText;
    }
}