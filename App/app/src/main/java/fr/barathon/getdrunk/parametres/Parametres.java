package fr.barathon.getdrunk.parametres;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import androidx.fragment.app.Fragment;

import fr.barathon.getdrunk.R;

public class Parametres extends Fragment {
    private CheckBox checkBoxHaptique, checkBoxNotif, checkBoxAutre;
    private Button btnRetour;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View rootView = inflater.inflate(R.layout.les_parametres, container, false);
        checkBoxHaptique = rootView.findViewById(R.id.checkBox);
        checkBoxNotif = rootView.findViewById(R.id.checkBox2);
        checkBoxAutre = rootView.findViewById(R.id.checkBox3);
        btnRetour = rootView.findViewById(R.id.btnRetour);
        btnRetour.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                getActivity().onBackPressed();
            }
        });

        return rootView;
    }
}
