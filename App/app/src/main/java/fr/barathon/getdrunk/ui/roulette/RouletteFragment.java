package fr.barathon.getdrunk.ui.roulette;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import fr.barathon.getdrunk.R;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;

import fr.barathon.getdrunk.databinding.FragmentRouletteBinding;

public class RouletteFragment extends Fragment {

    private FragmentRouletteBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        RouletteViewModel homeViewModel =
                new ViewModelProvider(this).get(RouletteViewModel.class);

        binding = FragmentRouletteBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textHome;
        homeViewModel.getText().observe(getViewLifecycleOwner(), textView::setText);
        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() != null) {
            ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle("Roulette");
        }

        boolean isFirstLaunch = requireContext()
                .getSharedPreferences("app_preferences", 0)
                .getBoolean("is_first_launch", true);
        if (isFirstLaunch) {
            RouletteBottomSheetFragment bottomSheet = new RouletteBottomSheetFragment();
            bottomSheet.show(getParentFragmentManager(), "RouletteBottomSheet");

            requireContext()
                    .getSharedPreferences("app_preferences", 0)
                    .edit()
                    .putBoolean("is_first_launch", false)
                    .apply();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}