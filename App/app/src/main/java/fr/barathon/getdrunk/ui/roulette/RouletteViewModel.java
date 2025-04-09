package fr.barathon.getdrunk.ui.roulette;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class RouletteViewModel extends ViewModel {

    private final MutableLiveData<String> mText;

    public RouletteViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("This is home fragment");
    }

    public LiveData<String> getText() {
        return mText;
    }
}