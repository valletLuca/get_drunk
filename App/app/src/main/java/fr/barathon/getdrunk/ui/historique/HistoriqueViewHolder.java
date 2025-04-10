package fr.barathon.getdrunk.ui.historique;

import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import fr.barathon.getdrunk.R;

public class HistoriqueViewHolder extends RecyclerView.ViewHolder {
    public ImageView imageBar;
    public TextView textBarName;
    public TextView textDate;

    public HistoriqueViewHolder(@NonNull View itemView) {
        super(itemView);
        imageBar = itemView.findViewById(R.id.image_bar);
        textBarName = itemView.findViewById(R.id.text_bar_name);
        textDate = itemView.findViewById(R.id.text_date);
    }
}
