/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.roulette;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.button.MaterialButton;

import fr.barathon.getdrunk.R;
import fr.barathon.getdrunk.network.GoogleMapsScraper;

/**
 * Dialog qui affiche les détails d'un bar sélectionné après le tirage au sort
 */
public class BarResultDialog extends DialogFragment {

    private static final String ARG_BAR_NAME = "bar_name";
    private static final String ARG_BAR_DISTANCE = "bar_distance";
    private static final String ARG_BAR_ADDRESS = "bar_address";
    private static final String ARG_BAR_RATING = "bar_rating";
    private static final String ARG_HAS_IMAGE = "has_image";

    private String barName;
    private String barDistance;
    private String barAddress;
    private float barRating;
    private boolean hasImage;

    private String googleMapsUrl;
    private Bitmap barImage; // Stored in memory, not in arguments

    public static BarResultDialog newInstance(String barName, String barDistance, String barAddress, float barRating) {
        return newInstance(barName, barDistance, barAddress, barRating, null);
    }

    public static BarResultDialog newInstance(String barName, String barDistance, String barAddress, float barRating,
            Bitmap barImage) {
        BarResultDialog dialog = new BarResultDialog();
        Bundle args = new Bundle();
        args.putString(ARG_BAR_NAME, barName);
        args.putString(ARG_BAR_DISTANCE, barDistance);
        args.putString(ARG_BAR_ADDRESS, barAddress);
        args.putFloat(ARG_BAR_RATING, barRating);
        args.putBoolean(ARG_HAS_IMAGE, barImage != null);
        dialog.setArguments(args);
        dialog.barImage = barImage; // Store bitmap directly in the instance
        

        return dialog;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(DialogFragment.STYLE_NO_TITLE, R.style.DialogStyle);

        if (getArguments() != null) {
            barName = getArguments().getString(ARG_BAR_NAME, "");
            barDistance = getArguments().getString(ARG_BAR_DISTANCE, "");
            barAddress = getArguments().getString(ARG_BAR_ADDRESS, "");
            barRating = getArguments().getFloat(ARG_BAR_RATING, 5.0f);
            hasImage = getArguments().getBoolean(ARG_HAS_IMAGE, false);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.popup_bar_result, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Récupérer les vues
        TextView tvBarName = view.findViewById(R.id.tvBarName);
        TextView tvDistance = view.findViewById(R.id.tvDistance);
        TextView tvAddress = view.findViewById(R.id.tvAddress);
        RatingBar ratingBar = view.findViewById(R.id.ratingBar);
        ImageView ivBarImage = view.findViewById(R.id.ivBarImage);
        MaterialButton btnViewMap = view.findViewById(R.id.btnViewMap);
        MaterialButton btnClose = view.findViewById(R.id.btnClose);
        CardView cardView = (CardView) view;

        // Définir les données du bar
        tvBarName.setText(barName);
        tvDistance.setText(barDistance);
        tvAddress.setText(barAddress);
        ratingBar.setRating(barRating);

        // Set the bar image if available
        if (barImage != null) {
            ivBarImage.setImageBitmap(barImage);
        } else if (hasImage) {
            // If we don't have the bitmap but know we should, try to fetch it
            fetchBarImage(ivBarImage);
        } else {
            // Use default image from drawable
            ivBarImage.setImageResource(R.drawable.img_bar);
        }

        // Animer l'apparition du dialogue
        Animation fadeIn = AnimationUtils.loadAnimation(getContext(), android.R.anim.fade_in);
        fadeIn.setDuration(500);
        cardView.startAnimation(fadeIn);

        // Configurer les boutons
        btnViewMap.setOnClickListener(v -> {
            // Ouvrir Google Maps avec l'adresse
            Log.d("BarResultDialog", "Opening Google Maps for: " + barName + " at " + barAddress);
            openGoogleMaps(barAddress, barName);
        });

        btnClose.setOnClickListener(v -> {
            dismiss();
        });
    }

    /**
     * Fetch the bar image if it wasn't passed directly
     */
    private void fetchBarImage(ImageView imageView) {
        if (barName != null && !barName.isEmpty() && getActivity() != null) {
            // Attempt to fetch the image directly using the GoogleMapsScraper
            GoogleMapsScraper.loadBarImage(barName, 0, 0, imageView);
        }
    }

    /**
     * Ouvre Google Maps avec l'adresse spécifiée
     */
    private void openGoogleMaps(String address, String barName) {

        try {
            // Créer l'URI pour Google Maps
            Log.d("OpenGoogleMaps", "Opening Google Maps with address: " + address + " and bar name: " + barName);
            Uri uri = Uri.parse("https://www.google.com/maps/search/" + Uri.encode(barName) + "+" + Uri.encode(address));
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(intent);
        } catch (Exception e) {
            // Gérer l'erreur si Google Maps n'est pas installé ou si l'URI est invalide
            Log.e("OpenGoogleMaps", "Error opening Google Maps: " + e.getMessage());
            // Optionnel : Afficher un message à l'utilisateur
            if (getActivity() != null) {
                Toast.makeText(getActivity(), "Impossible d'ouvrir Google Maps", Toast.LENGTH_SHORT).show();
            }
        }
    }
}