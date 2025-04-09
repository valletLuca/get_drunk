/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.roulette;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ImageView;
import android.widget.HorizontalScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import fr.barathon.getdrunk.databinding.FragmentRouletteBinding;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import com.google.android.gms.tasks.OnSuccessListener;

import android.location.Location;
import androidx.core.app.ActivityCompat;
import android.Manifest;
import fr.barathon.getdrunk.OverpassResponse;
import fr.barathon.getdrunk.OverpassService;
import android.util.Log;
import android.content.pm.PackageManager;

import fr.barathon.getdrunk.R;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class RouletteFragment extends Fragment {
    private FusedLocationProviderClient fusedLocationClient;
    private double latitude;
    private double longitude;

    private static final String BASE_URL = "https://overpass-api.de/";
    private static final String QUERY_TEMPLATE = "[out:json];(node[\"amenity\"=\"bar\"](around:1000,%f,%f););out body;";
    private static final int REQUEST_LOCATION_PERMISSION = 1;

    private FragmentRouletteBinding binding;
    private LinearLayout barsContainer;
    private HorizontalScrollView horizontalScrollView;
    private List<BarData> barDataList;
    private List<View> barViews = new ArrayList<>();
    private Random random = new Random();
    private int selectedBarIndex = -1;
    private int cardWidth = 120; // Width of each bar card in dp
    private boolean isAnimating = false;
    private Handler handler = new Handler(Looper.getMainLooper());

    // Animation constants
    private static final int ANIMATION_CYCLES = 5; // Number of full cycles before slowing down
    private static final int ANIMATION_DURATION = 8000; // Total animation duration in ms
    private static final int ANIMATION_STAGE_1_DURATION = 2000; // Fast cycling duration
    private static final float DECELERATION_FACTOR = 5.5f; // Higher = more abrupt stop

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

        // Get references to views
        barsContainer = view.findViewById(R.id.barsContainer);
        horizontalScrollView = view.findViewById(R.id.horizontalScrollView);

        // Add placeholder bar cards
        populateBarList();

        // Set up draw button click listener
        view.findViewById(R.id.btnDraw).setOnClickListener(v -> {
            if (!isAnimating) {
                startRouletteAnimation();
            }
        });

        boolean isFirstLaunch = requireContext()
                .getSharedPreferences("app_preferences", 0)
                .getBoolean("is_first_launch", true);
        if (isFirstLaunch) {
            showWarningBottomSheet();
        }
        // Géolocalisation de l'utilisateur
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this.getActivity());

        // Vérifier si la permission est accordée
        if (ContextCompat.checkSelfPermission(this.getActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            // Si la permission est accordée, récupérer la localisation
            getLastLocation();
        } else {
            // Si la permission n'est pas accordée, demander la permission
            ActivityCompat.requestPermissions(this.getActivity(),
                    new String[] { Manifest.permission.ACCESS_FINE_LOCATION }, REQUEST_LOCATION_PERMISSION);
        }

        //API

        // Créer l'instance Retrofit
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        // Créer le service API
        OverpassService service = retrofit.create(OverpassService.class);

        // Créer la requête pour récupérer les bars
        String query = String.format(Locale.US,"[out:json];node[amenity~\"bar|cafe|nightclub|biergarten\"](around:5000,%f,%f);out;", latitude, longitude);
        // Effectuer la requête
        service.getNearbyBars(query).enqueue(new Callback<OverpassResponse>() {
            @Override
            public void onResponse(Call<OverpassResponse> call, Response<OverpassResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Afficher la réponse dans le log
                    Log.d("Overpass", "Réponse réussie :");
                    for (OverpassResponse.Element element : response.body().elements) {
                        if (element.tags != null && element.tags.amenity != null) {
                            Log.d("Overpass", element.tags.amenity.toUpperCase() + " trouvé : " +
                                    element.tags.name + " à Lat: " + element.lat + ", Lon: " + element.lon);
                        }
                    }
                } else {
                    Log.e("Overpass", "Erreur dans la réponse");
                    Log.e("Overpass", "Code d'erreur : " + response.code());
                }
            }

            @Override
            public void onFailure(Call<OverpassResponse> call, Throwable t) {
                Log.e("Overpass", "Erreur réseau : " + t.getMessage());
            }
        });
    }
    /**
     * Calcule la distance approximative en mètres entre deux points géographiques
     */
    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        // Rayon de la Terre en mètres
        final int R = 6371000;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return R * c;
    }

    /**
     * Mise à jour des cartes de bar avec les données réelles
     */
    private void updateBarCards() {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                populateBarList();
            });
        }
    }

    /**
     * Initialise la liste de bars pour l'animation
     */
    private void populateBarList() {
        // Clear any existing views
        if (barsContainer != null) {
            barsContainer.removeAllViews();
            barViews.clear();

            // Si la liste n'est pas encore initialisée, créer des données de démonstration
            if (barDataList == null || barDataList.isEmpty()) {
                barDataList = new ArrayList<>();
                barDataList.add(new BarData("Le Chariot", "~350m", "18 Rue de l'Abreuvoir, 67000\nStrasbourg"));
                barDataList.add(new BarData("Corner Pub", "~450m", "25 Rue des Tonneliers, 67000\nStrasbourg"));
                barDataList.add(new BarData("Irish Bar", "~520m", "13 Place Kléber, 67000\nStrasbourg"));
                barDataList.add(new BarData("Café des Arts", "~290m", "5 Rue des Bouchers, 67000\nStrasbourg"));
                barDataList.add(new BarData("Bar à Vin", "~380m", "8 Rue du Miroir, 67000\nStrasbourg"));
                barDataList.add(new BarData("Chez Dupont", "~420m", "22 Quai des Bateliers, 67000\nStrasbourg"));
                barDataList
                        .add(new BarData("Le Troquet", "~500m", "32 Rue du Vieux Marché aux Vins, 67000\nStrasbourg"));
                barDataList.add(new BarData("Pub O'Malley", "~330m", "4 Rue des Francs Bourgeois, 67000\nStrasbourg"));
                barDataList.add(new BarData("La Guinguette", "~410m", "12 Rue des Dentelles, 67000\nStrasbourg"));
                barDataList.add(new BarData("Brasserie du Port", "~280m", "5 Place Gutenberg, 67000\nStrasbourg"));
            }

            // Créer une copie pour l'animation (répéter plusieurs fois pour effet infini)
            List<BarData> animationList = new ArrayList<>();

            // Répéter les mêmes bars plusieurs fois pour créer l'illusion d'un défilement
            // infini
            for (int i = 0; i < 10; i++) {
                animationList.addAll(barDataList);
            }

            // Ajouter les cartes de bar au conteneur
            LayoutInflater inflater = LayoutInflater.from(getContext());
            for (BarData barData : animationList) {
                View barView = inflater.inflate(R.layout.bar_roulette_card, barsContainer, false);

                // Définir les données du bar dans les vues
                TextView nameTextView = barView.findViewById(R.id.tvBarName);
                TextView distanceTextView = barView.findViewById(R.id.tvBarDistance);
                ImageView barImageView = barView.findViewById(R.id.ivBarImage);

                nameTextView.setText(barData.getName());
                distanceTextView.setText(barData.getDistance());

                // Stocker la vue pour référence ultérieure
                barViews.add(barView);

                // Ajouter la vue du bar au conteneur
                barsContainer.addView(barView);
            }

            // S'assurer que le défilement horizontal est à la position 0
            horizontalScrollView.scrollTo(0, 0);
        }
    }

    /**
     * Start the roulette animation
     */
    private void startRouletteAnimation() {
        // Prevent multiple animations
        if (isAnimating)
            return;
        isAnimating = true;

        // Disable the button during animation
        binding.btnDraw.setEnabled(false);

        // Reset any previous selection highlights
        resetCardHighlights();

        // Calculer les paramètres d'animation
        float density = getResources().getDisplayMetrics().density;

        // Prendre en compte les marges horizontales (8dp de chaque côté = 16dp au
        // total)
        int cardMargins = (int) (16 * density);
        int cardWidthPixels = (int) (cardWidth * density);
        int totalCardWidth = cardWidthPixels + cardMargins; // Largeur totale avec les marges

        int screenWidth = getResources().getDisplayMetrics().widthPixels;

        // Sélectionner un bar aléatoirement dans la liste originale
        int randomBarIndex = random.nextInt(barDataList.size());

        // Nombre de répétitions dans la liste animée avant que le bar choisi apparaisse
        int repetitions = 3;

        // On calcule à quel endroit exact (en pixels) le bar choisi doit s'arrêter
        // en tenant compte des marges
        int targetBarPosition = (repetitions * barDataList.size() + randomBarIndex) * totalCardWidth;

        // Calculer le décalage pour centrer exactement le bar sélectionné sous la
        // flèche
        int middleOffset = (screenWidth / 2) - (totalCardWidth / 2);

        // Position finale de défilement pour que le bar choisi soit centré
        final int finalScrollPosition = targetBarPosition - middleOffset;

        // On mémorise l'index exact du bar qui sera au milieu pour le highlight
        selectedBarIndex = repetitions * barDataList.size() + randomBarIndex;

        // S'assurer que l'index est valide
        if (selectedBarIndex >= barViews.size()) {
            selectedBarIndex = (barViews.size() / 2) + (randomBarIndex % barDataList.size());
        }

        // Animation en deux phases
        // Phase 1: Défilement rapide et constant (comme CSGO)
        ValueAnimator fastAnimator = ValueAnimator.ofInt(0, barDataList.size() * totalCardWidth * ANIMATION_CYCLES);
        fastAnimator.setDuration(ANIMATION_STAGE_1_DURATION);
        fastAnimator.setInterpolator(new AccelerateDecelerateInterpolator());

        // Phase 2: Ralentissement progressif jusqu'à la position finale
        ValueAnimator slowAnimator = ValueAnimator.ofInt(0, finalScrollPosition);
        slowAnimator.setDuration(ANIMATION_DURATION - ANIMATION_STAGE_1_DURATION);
        slowAnimator.setInterpolator(new DecelerateInterpolator(DECELERATION_FACTOR));

        // Écouteur pour la phase rapide
        fastAnimator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            // On utilise modulo pour créer un effet cyclique durant la phase rapide
            int cyclicValue = value % (barDataList.size() * totalCardWidth);
            horizontalScrollView.scrollTo(cyclicValue, 0);
        });

        // Écouteur pour la phase lente
        slowAnimator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            horizontalScrollView.scrollTo(value, 0);
        });

        // Transition de la phase rapide à la phase lente
        fastAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Position de départ pour la phase lente (un peu avant la position finale)
                int startPosition = Math.max(0, finalScrollPosition - (barDataList.size() * totalCardWidth));
                horizontalScrollView.scrollTo(startPosition, 0);

                // Démarrer la phase de ralentissement
                slowAnimator.start();
            }
        });

        // Finalisation de l'animation
        slowAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Mettre en évidence le bar sélectionné
                highlightSelectedBar();

                // Délai supplémentaire pour laisser le ScrollView se stabiliser complètement
                handler.postDelayed(() -> {
                    // Déterminer quel bar est réellement visible au centre de l'écran
                    // en calculant sa position exacte en tenant compte des marges
                    int currentScrollX = horizontalScrollView.getScrollX();
                    int centerX = currentScrollX + (screenWidth / 2);

                    // Utiliser la largeur totale (avec marges) pour déterminer l'index
                    int barIndexAtCenter = centerX / totalCardWidth;

                    // Convertir en index dans la liste originale
                    int originalBarIndex = barIndexAtCenter % barDataList.size();

                    // Log pour déboguer
                    Log.d("RouletteDebug", "ScrollX: " + currentScrollX +
                            ", CenterX: " + centerX +
                            ", BarAtCenter: " + barIndexAtCenter +
                            ", OriginalIndex: " + originalBarIndex);

                    // Réactiver le bouton et terminer l'animation
                    binding.btnDraw.setEnabled(true);
                    isAnimating = false;

                    // Utiliser cet index pour afficher la popup
                    showBarResultDialog(originalBarIndex);
                }, 100); // Délai pour stabilisation avant de calculer
            }
        });

        // Démarrer l'animation rapide
        fastAnimator.start();
    }

    /**
     * Affiche la popup avec les informations du bar sélectionné
     */
    private void showBarResultDialog(int barIndex) {
        // Utiliser directement l'index du bar dans la liste originale
        if (barIndex >= 0 && barIndex < barDataList.size()) {
            BarData selectedBar = barDataList.get(barIndex);

            // Créer et afficher le dialogue
            BarResultDialog dialog = BarResultDialog.newInstance(
                    selectedBar.getName(),
                    selectedBar.getDistance(),
                    selectedBar.getAddress(),
                    5.0f // Note par défaut pour l'exemple
            );

            dialog.show(getChildFragmentManager(), "BarResultDialog");
        }
    }

    /**
     * Reset all card highlights to default state
     */
    private void resetCardHighlights() {
        for (View barView : barViews) {
            View cardContent = barView.findViewById(R.id.barCardContent);
            if (cardContent != null) {
                cardContent.animate().scaleX(1f).scaleY(1f).setDuration(100).start();
            }
        }
    }

    /**
     * Highlight the selected bar card
     */
    private void highlightSelectedBar() {
        if (selectedBarIndex >= 0 && selectedBarIndex < barViews.size()) {
            View selectedView = barViews.get(selectedBarIndex);
            View cardContent = selectedView.findViewById(R.id.barCardContent);

            if (cardContent != null) {
                cardContent.animate()
                        .scaleX(1.1f)
                        .scaleY(1.1f)
                        .setDuration(300)
                        .start();
            }
        }
    }

    /**
     * Helper class to hold bar data
     */
    private static class BarData {
        private String name;
        private String distance;
        private String address;

        public BarData(String name, String distance) {
            this(name, distance, "");
        }

        public BarData(String name, String distance, String address) {
            this.name = name;
            this.distance = distance;
            this.address = address;
        }

        public String getName() {
            return name;
        }

        public String getDistance() {
            return distance;
        }

        public String getAddress() {
            return address;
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

    // Méthode pour récupérer la dernière localisation de l'utilisateur
    private void getLastLocation() {
        if (ActivityCompat.checkSelfPermission(this.getActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this.getActivity(),
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this.getActivity(), new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        if (location != null) {
                            latitude = location.getLatitude();
                            longitude = location.getLongitude();
                            Log.d("Location", "Latitude: " + latitude + ", Longitude: " + longitude);
                        } else {
                            Log.e("Location", "La localisation est introuvable.");
                        }
                    }
                });
    }
}