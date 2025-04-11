/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.historique;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

import fr.barathon.getdrunk.R;
import fr.barathon.getdrunk.data.AppDatabase;
import fr.barathon.getdrunk.databinding.FragmentHistoriqueBinding;

public class HistoriqueFragment extends Fragment {
    private RecyclerView recyclerView;
    private HistoriqueAdapter adapter;
    private Button btnDeleteAll;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_historique, container, false);

        btnDeleteAll = root.findViewById(R.id.btnAcceptWarning3);
        btnDeleteAll.setOnClickListener(view -> {
            DeleteHistoriqueBottomSheet bottomSheet = new DeleteHistoriqueBottomSheet();
            bottomSheet.setListener(() -> {;
                AppDatabase db = Room.databaseBuilder(requireContext(),
                                AppDatabase.class, "barathon_database")
                        .fallbackToDestructiveMigration()
                        .allowMainThreadQueries() // À éviter en production, utilisez plutôt AsyncTask ou LiveData
                        .build();
                db.historiqueDao().deleteAllHistoriques();
                adapter.updateData(new ArrayList<>()); // Mettre à jour l'adaptateur avec une liste vide
            });
            bottomSheet.show(getChildFragmentManager(), "DeleteHistoriqueBottomSheet");
        });

        recyclerView = root.findViewById(R.id.recycler_historique);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // Initialiser avec une liste vide
        adapter = new HistoriqueAdapter(getContext(), new ArrayList<>());
        recyclerView.setAdapter(adapter);

        loadHistorique();

        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        NavController navController = Navigation.findNavController(view);
        FloatingActionButton fab = view.findViewById(R.id.fab_parametre);
        fab.setOnClickListener(v -> {
            navController.navigate(R.id.action_navigation_historique_to_parametres);
        });
    }

    private void loadHistorique() {
        AppDatabase db = Room.databaseBuilder(requireContext(),
                        AppDatabase.class, "barathon_database")
                .fallbackToDestructiveMigration()
                .allowMainThreadQueries() // À éviter en production, utilisez plutôt AsyncTask ou LiveData
                .build();

        List<HistoriqueWithBar> historiqueList = db.historiqueDao().getAllHistoriquesWithBars();
        adapter.updateData(historiqueList);
    }
}