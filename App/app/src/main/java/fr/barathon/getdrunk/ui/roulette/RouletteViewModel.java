/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.roulette;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class RouletteViewModel extends ViewModel {

    private final MutableLiveData<String> mText;
    private final MutableLiveData<Float> maxDistance = new MutableLiveData<>(2.5f);

    public void setMaxDistance(float distance) {
        maxDistance.setValue(distance);
    }

    public RouletteViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("This is home fragment");
    }

    public LiveData<String> getText() {
        return mText;
    }

    public LiveData<Float> getMaxDistance() {
        return maxDistance;
    }

    public float getMaxDistanceValue() {
        return maxDistance.getValue() != null ? maxDistance.getValue() : 2.5f;
    }
}