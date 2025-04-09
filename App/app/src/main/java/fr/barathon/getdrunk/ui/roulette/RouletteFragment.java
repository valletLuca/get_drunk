package fr.barathon.getdrunk.ui.roulette;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import fr.barathon.getdrunk.R;
import fr.barathon.getdrunk.databinding.FragmentRouletteBinding;

public class RouletteFragment extends Fragment {

    private FragmentRouletteBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
            ViewGroup container, Bundle savedInstanceState) {
        RouletteViewModel homeViewModel = new ViewModelProvider(this).get(RouletteViewModel.class);

        binding = FragmentRouletteBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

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
            showWarningBottomSheet();
        }
    }

    private void showWarningBottomSheet() {
        WarningBottomSheetDialog bottomSheet = WarningBottomSheetDialog.newInstance();
        bottomSheet.show(getChildFragmentManager(), "WarningBottomSheet");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}