package fr.barathon.getdrunk.parametres;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import fr.barathon.getdrunk.MainActivity;
import fr.barathon.getdrunk.R;

public class Parametres extends Fragment {

    private CheckBox checkBoxHaptique, checkBoxNotif, checkBoxAutre;
    private Button btnRetour;

    private SharedPreferences prefs;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.les_parametres, container, false);

        // Initialisation des composants
        checkBoxHaptique = rootView.findViewById(R.id.checkBox);
        checkBoxNotif = rootView.findViewById(R.id.checkBox2);
        btnRetour = rootView.findViewById(R.id.btnRetour);

        // Initialisation des préférences partagées
        prefs = requireActivity().getSharedPreferences("user_settings", getContext().MODE_PRIVATE);

        // Appliquer les états sauvegardés
        checkBoxHaptique.setChecked(prefs.getBoolean("haptique_enabled", true));
        checkBoxNotif.setChecked(prefs.getBoolean("notif_enabled", true));

        // Sauvegarder les modifications
        checkBoxHaptique.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean("haptique_enabled", isChecked).apply());

        checkBoxNotif.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean("notif_enabled", isChecked).apply());

        checkBoxHaptique.setOnCheckedChangeListener((buttonView, isChecked) -> {
            getActivity().getSharedPreferences("user_settings", getContext().MODE_PRIVATE)
                    .edit()
                    .putBoolean("haptique_enabled", isChecked)
                    .apply();
        });

        SharedPreferences prefs = getActivity().getSharedPreferences("user_settings", getContext().MODE_PRIVATE);
        checkBoxHaptique.setChecked(prefs.getBoolean("haptique_enabled", true)); // true par défaut



        // Bouton retour
        btnRetour.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).refreshAfterParams();
            }
            requireActivity().onBackPressed();
        });


        return rootView;
    }
}
