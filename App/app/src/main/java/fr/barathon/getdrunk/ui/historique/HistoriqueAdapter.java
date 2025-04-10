package fr.barathon.getdrunk.ui.historique;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import com.bumptech.glide.Glide;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.sql.Date;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

import fr.barathon.getdrunk.R;

public class HistoriqueAdapter extends RecyclerView.Adapter<HistoriqueViewHolder> {
    private List<HistoriqueWithBar> historiqueList;
    private Context context;

    public HistoriqueAdapter(Context context, List<HistoriqueWithBar> historiqueList) {
        this.context = context;
        this.historiqueList = historiqueList;
    }

    @NonNull
    @Override
    public HistoriqueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_historique, parent, false);
        return new HistoriqueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoriqueViewHolder holder, int position) {
        HistoriqueWithBar item = historiqueList.get(position);

        // Afficher le nom du bar
        holder.textBarName.setText(item.bar.nom);

        // Afficher la date au format relatif
        holder.textDate.setText(getTimeAgo(item.historique.date.getTime()));

        // Charger l'image du bar
        if (item.bar.image != null) {
            // Si l'image est stockée comme byte[]
            Glide.with(context)
                    .load(item.bar.image)
                    .centerCrop()
                    .into(holder.imageBar);
        }
    }

    @Override
    public int getItemCount() {
        return historiqueList.size();
    }

    public void updateData(List<HistoriqueWithBar> newData) {
        this.historiqueList = newData;
        notifyDataSetChanged();
    }

    private String getTimeAgo(long timeInMillis) {
        long now = System.currentTimeMillis();
        long diff = now - timeInMillis;

        // Conversion en différentes unités
        long minutes = diff / (60 * 1000);
        long hours = diff / (60 * 60 * 1000);
        long days = diff / (24 * 60 * 60 * 1000);

        if (minutes < 60) {
            return "il y a " + minutes + " min";
        } else if (hours < 24) {
            if (hours == 1) {
                return "il y a " + hours + " heure";
            }
            return "il y a " + hours + " heures";
        } else {
            return "il y a " + days + " jours";
        }
    }
}
