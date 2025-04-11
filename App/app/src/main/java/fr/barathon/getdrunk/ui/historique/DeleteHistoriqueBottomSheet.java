package fr.barathon.getdrunk.ui.historique;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import fr.barathon.getdrunk.R;

public class DeleteHistoriqueBottomSheet extends BottomSheetDialogFragment {

    public interface DeleteHistoriqueListener {
        void onConfirmDelete();
    }

    private DeleteHistoriqueListener listener;

    public void setListener(DeleteHistoriqueListener listener) {
        this.listener = listener;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_historique, container, false);

        Button btnConfirm = view.findViewById(R.id.btnAcceptWarning2);
        Button btnCancel = view.findViewById(R.id.btnAcceptWarning);

        btnConfirm.setOnClickListener(v -> {
            if (listener != null) {
                listener.onConfirmDelete();
            }
            dismiss();
        });

        btnCancel.setOnClickListener(v -> dismiss());

        return view;
    }
}