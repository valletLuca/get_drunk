package fr.barathon.getdrunk.ui.roulette;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;

import fr.barathon.getdrunk.R;

public class WarningBottomSheetDialog extends BottomSheetDialogFragment {

    private WarningListener warningListener;

    public interface WarningListener {
        void onAcceptWarning();
    }

    public static WarningBottomSheetDialog newInstance() {
        return new WarningBottomSheetDialog();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            warningListener = (WarningListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " must implement WarningListener");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(BottomSheetDialogFragment.STYLE_NORMAL, R.style.BottomSheetDialog);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_warning, container, false);

        // Make dialog non-cancelable by clicking outside
        setCancelable(false);

        // Setup accept button
        MaterialButton btnAccept = view.findViewById(R.id.btnAccept);
        btnAccept.setOnClickListener(v -> {
            // Notify the listener that user has accepted
            if (warningListener != null) {
                warningListener.onAcceptWarning();
            }
            dismiss();
        });

        // Setup drag handle for dismissal
        View dragHandle = view.findViewById(R.id.dragHandle);
        dragHandle.setOnClickListener(v -> {
            // Allow dismiss only through the button
        });

        return view;
    }

    @Override
    public void onStart() {
        super.onStart();

        // Get the bottom sheet behavior
        View bottomSheet = getDialog().findViewById(com.google.android.material.R.id.design_bottom_sheet);
        BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);

        // Force expansion
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);

        // Add bottom sheet callback to handle drag behavior
        behavior.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View bottomSheet, int newState) {
                if (newState == BottomSheetBehavior.STATE_HIDDEN) {
                    dismiss();
                }
            }

            @Override
            public void onSlide(@NonNull View bottomSheet, float slideOffset) {
                // No action needed
            }
        });
    }

    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        // You can handle cancellation here if needed
    }
}