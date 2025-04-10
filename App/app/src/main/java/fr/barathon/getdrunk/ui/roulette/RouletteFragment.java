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
import android.location.Address;
import android.location.Geocoder;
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
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import fr.barathon.getdrunk.data.AppDatabase;
import fr.barathon.getdrunk.data.Converters;
import fr.barathon.getdrunk.databinding.FragmentRouletteBinding;
import fr.barathon.getdrunk.model.Adresse;
import fr.barathon.getdrunk.model.Bar;
import fr.barathon.getdrunk.model.Historique;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.slider.RangeSlider;
import com.google.android.material.slider.Slider;

import android.location.Location;
import androidx.core.app.ActivityCompat;
import androidx.room.Room;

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
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import android.os.AsyncTask;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import fr.barathon.getdrunk.BarImageProvider;
import fr.barathon.getdrunk.network.GoogleMapsScraper;

public class RouletteFragment extends Fragment {
    private String city_;
    private String houseNumber_;
    private String postcode_;
    private String street_;
    private String country_;
    private FusedLocationProviderClient fusedLocationClient;
    private double latitude;
    private double longitude;

    private static final String BASE_URL = "https://overpass-api.de/";
    private static final int REQUEST_LOCATION_PERMISSION = 1;

    private FragmentRouletteBinding binding;
    private LinearLayout barsContainer;
    private HorizontalScrollView horizontalScrollView;
    private List<BarData> barDataList = new ArrayList<>();
    private List<View> barViews = new ArrayList<>();
    private Random random = new Random();
    private int maximumDistance;
    private int selectedBarIndex = -1;
    private int cardWidth = 120; // Width of each bar card in dp
    private boolean isAnimating = false;
    private Handler handler = new Handler(Looper.getMainLooper());
    private ProgressBar loadingSpinner;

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
        reloadBars(view);

        // DEBUT SLIDER
        this.maximumDistance = 2500;
        RangeSlider maxDistanceSlider = view.findViewById(R.id.sliderDistance);
        maxDistanceSlider.setValueFrom(0);
        maxDistanceSlider.setValueTo(10);
        maxDistanceSlider.setStepSize(0.1f);
        maxDistanceSlider.setValues(new ArrayList<>(List.of(maximumDistance / 1000.0f)));

        TextView tvDistance = view.findViewById(R.id.tvDistance);
        tvDistance.setText(String.format(Locale.getDefault(), "Distance maximum: %.1f km", maximumDistance / 1000.0));

        maxDistanceSlider.setLabelFormatter(value -> String.format(Locale.getDefault(), "%.1f km", value));
        maxDistanceSlider.addOnSliderTouchListener(new RangeSlider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull RangeSlider slider) {
                // Appelé quand l'utilisateur commence à toucher le slider (optionnel)
            }

            @Override
            public void onStopTrackingTouch(@NonNull RangeSlider slider) {
                // Convert slider value to meters (value is in km, multiply by 1000 for meters)
                maximumDistance = (int) (slider.getValues().get(0) * 1000);
                Log.d("RouletteFragment", "Distance max: " + maximumDistance + " meters");
                // Update the bar cards based on the new distance
                tvDistance.setText(String.format(Locale.getDefault(), "Distance maximum: %.1f km", maximumDistance / 1000.0));
                // Reload bars with the new distance value
                getLastLocation();
            }
        });
        //FIN SLIDER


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
    }

    /* Bar loadings */
    private void reloadBars(View view) {
        // Get references to views
        barsContainer = view.findViewById(R.id.barsContainer);
        horizontalScrollView = view.findViewById(R.id.horizontalScrollView);
        loadingSpinner = view.findViewById(R.id.loadingSpinner);

        // Show spinner and hide scrollView initially
        loadingSpinner.setVisibility(View.VISIBLE);
        horizontalScrollView.setVisibility(View.GONE);

        // Initialize with demo data first to ensure we have something to display
        initializeDemoData();

        // Add placeholder bar cards
        updateBarCardsUI();

        // Set up draw button click listener
        view.findViewById(R.id.btnDraw).setOnClickListener(v -> {
            saveDatabase();
            if (!isAnimating) {
                startRouletteAnimation();
            }
            saveHistorique();
        });

        // Reload the list of bars with the current location
        if (latitude != 0 && longitude != 0) {
            populateBarList();
        }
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
     * Initialize demo data as fallback
     */
    private void initializeDemoData() {
        barDataList.clear();

    }

    /**
     * Updates the UI with bar cards based on barDataList
     */

    private void updateBarCardsUI() {
        if (barsContainer == null)
            return;

        // Clear any existing views first
        barsContainer.removeAllViews();
        barViews.clear();

        // Hide loading spinner when updating with actual bar data
        if (loadingSpinner != null && barDataList.size() > 0) {
            loadingSpinner.setVisibility(View.GONE);
            horizontalScrollView.setVisibility(View.VISIBLE);
        }

        // Create a copy for the animation (repeat several times for infinite scrolling
        // effect)
        List<BarData> animationList = new ArrayList<>();

        // Repeat the same bars multiple times to create illusion of infinite scrolling
        for (int i = 0; i < 10; i++) {
            animationList.addAll(barDataList);
        }

        // Add bar cards to the container
        LayoutInflater inflater = LayoutInflater.from(getContext());
        for (BarData barData : animationList) {
            View barView = inflater.inflate(R.layout.bar_roulette_card, barsContainer, false);

            // Set bar data in views
            TextView nameTextView = barView.findViewById(R.id.tvBarName);
            TextView distanceTextView = barView.findViewById(R.id.tvBarDistance);
            ImageView barImageView = barView.findViewById(R.id.ivBarImage);

            nameTextView.setText(barData.getName());
            distanceTextView.setText(barData.getDistance());

            // Load image from Google Maps
            updateBarCardWithImage(barImageView, barData);

            // Store the view for later reference
            barViews.add(barView);

            // Add the bar view to the container
            barsContainer.addView(barView);
        }

        // Make sure horizontal scrolling is at position 0
        horizontalScrollView.scrollTo(0, 0);
    }

    /**
     * Start the roulette animation
     */
    private void startRouletteAnimation() {
        // Prevent multiple animations
        if (isAnimating)
            return;

        // Check if barDataList is empty
        if (barDataList.isEmpty()) {
            // Show a message or log the issue
            Log.d("RouletteFragment", "Cannot start animation - no bars available");
            return;
        }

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
                }, 100); // Délai pour stabilisation avant de calcupler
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

            // Créer et afficher le dialogue avec l'image du bar
            BarResultDialog dialog = BarResultDialog.newInstance(
                    selectedBar.getName(),
                    selectedBar.getDistance(),
                    selectedBar.getAddress(),
                    5.0f, // Note par défaut pour l'exemple
                    selectedBar.getImage() // Pass the bar image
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

                            // Now that we have location, fetch the list of bars
                            populateBarList();
                        } else {
                            Log.e("Location", "La localisation est introuvable.");
                            // Use a default location if real location is not available
                            latitude = 48.8566; // Paris latitude
                            longitude = 2.3522; // Paris longitude
                            populateBarList();
                        }
                    }
                });
    }

    /**
     * Initialise la liste de bars pour l'animation
     */
    private void populateBarList() {
        // Show loading spinner when starting to fetch bar data
        if (loadingSpinner != null) {
            loadingSpinner.setVisibility(View.VISIBLE);
            horizontalScrollView.setVisibility(View.GONE);
        }

        // Create the Retrofit instance
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        // Create the API service
        OverpassService service = retrofit.create(OverpassService.class);

        // Create the query to get nearby bars
        String query = String.format(Locale.US,
                "[out:json];node[amenity~\"bar|cafe|nightclub|biergarten\"](around:" + this.maximumDistance
                        + ",%f,%f);out;",
                latitude,
                longitude);

        // Make the request
        service.getNearbyBars(query).enqueue(new Callback<OverpassResponse>() {
            @Override
            public void onResponse(Call<OverpassResponse> call, Response<OverpassResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().elements != null) {
                    // Clear previous data
                    barDataList.clear();

                    // Log the response
                    Log.d("Overpass", "Réponse réussie :");

                    // Liste pour collecter tous les noms de bars
                    List<String> barNames = new ArrayList<>();

                    for (OverpassResponse.Element element : response.body().elements) {
                        if (element.tags != null && element.tags.get("amenity") != null && element.tags.get("name") != null && barDataList.size() < 10) { //CHANGER LE 10 PAR 10 + NB DANS L'HISTORIQUE
                            Log.d("Overpass", element.tags.get("amenity").toUpperCase() + " trouvé : " +
                                    element.tags.get("name") + " à Lat: " + element.lat + ", Lon: " + element.lon);
                            // Calculate distance between user's position and the bar
                            double distance = calculateDistance(latitude, longitude, element.lat, element.lon);
                            // Convert distance to meters
                            String distanceString = String.format(Locale.US, "%.0f m", distance);
                            // Extract address components

                            String address = getAddressFromCoordinates(element.lat, element.lon);
                            Log.e("Adresse", address);

                            // Create a new BarData instance with the distance
                            BarData barData = new BarData(element.tags.get("name"), distanceString, address, city_, houseNumber_, postcode_, street_, country_);
                            // Add the bar to the list
                            barDataList.add(barData);

                            // Collecter le nom du bar pour le préchargement des images
                            barNames.add(element.tags.get("name"));

                        }
                    }

                    // If we got no results, add some demo data
                    if (barDataList.isEmpty()) {
                        initializeDemoData();

                        // Collecter les noms des bars de démonstration
                        barNames.clear();
                        for (BarData barData : barDataList) {
                            barNames.add(barData.getName());
                        }
                    }

                    // Lancer le préchargement de toutes les images en parallèle
                    GoogleMapsScraper.preloadBarImages(barNames, latitude, longitude);
                    Log.d("ImageLoading", "Préchargement de " + barNames.size() + " images démarré");

                    // After processing is done, update the UI
                    if (isAdded() && getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            // At this point, barDataList has been populated
                            // updateBarCardsUI will be called which will hide the spinner
                            updateBarCardsUI();
                        });
                    }
                } else {
                    Log.e("Overpass", "Erreur dans la réponse");
                    if (response.code() > 0) {
                        Log.e("Overpass", "Code d'erreur : " + response.code());
                    }
                    // Retry
                    reloadBars(getView());

                }
            }

            @Override
            public void onFailure(Call<OverpassResponse> call, Throwable t) {
                Log.e("RouletteFragment", "Error fetching bars: " + t.getMessage());

                // Hide loading spinner on error
                if (getActivity() != null && isAdded()) {
                    getActivity().runOnUiThread(() -> {
                        if (loadingSpinner != null) {
                            loadingSpinner.setVisibility(View.GONE);
                            horizontalScrollView.setVisibility(View.VISIBLE);
                        }
                    });
                }

                reloadBars(getView());
            }
        });
    }

    /**
     * Update bar card with image from Google Maps
     */
    private void updateBarCardWithImage(ImageView imageView, BarData barData) {
        // Find the spinner view in the parent layout
        View parent = (View) imageView.getParent();
        ProgressBar imageSpinner = parent.findViewById(R.id.imageLoadingSpinner);

        if (barData.getImage() != null) {
            // Image déjà chargée, l'utiliser directement
            imageView.setImageBitmap(barData.getImage());
            // Hide the spinner when image is loaded
            if (imageSpinner != null) {
                imageSpinner.setVisibility(View.GONE);
            }
            return;
        }

        // Vérifier si l'image est déjà dans le cache
        Bitmap cachedImage = GoogleMapsScraper.getCachedImage(barData.getName());
        if (cachedImage != null) {
            // Image trouvée dans le cache du préchargement
            barData.setImage(cachedImage);
            imageView.setImageBitmap(cachedImage);
            // Hide the spinner when cached image is used
            if (imageSpinner != null) {
                imageSpinner.setVisibility(View.GONE);
            }
            return;
        }

        // Vérifier si le bar n'est pas déjà dans la BDD
        AppDatabase appDatabase = Room.databaseBuilder(
                requireContext(),
                AppDatabase.class,
                "barathon_database"
        ).allowMainThreadQueries()
                .build();

        Log.d("DATABASE_DEBUG", "Recherche de l'image dans la BDD pour le bar: " + barData.getName() + " à " + barData.city);
        Bar existingBar = appDatabase.barDao().findByNameAndCity(barData.getName(), barData.city);
        if (existingBar != null) {
            Log.d("DATABASE_DEBUG", "Bar existant trouvée: " + existingBar.nom);
            // Image trouvée dans la BDD
            barData.setImage(Converters.toBitmap(existingBar.image));
            imageView.setImageBitmap(barData.getImage());
            Log.d("DATABASE_DEBUG", "Utilisation de l'image présente dans la BDD");
            // Hide the spinner when cached image is used
            if (imageSpinner != null) {
                imageSpinner.setVisibility(View.GONE);
            }
            return;
        }
        Log.d("DATABASE_DEBUG", "Aucune image trouvée pour le bar: " + barData.getName());


        // Placer une image placeholder en attendant
        imageView.setImageResource(R.drawable.ic_bar_placeholder);
        // Show the spinner while loading
        if (imageSpinner != null) {
            imageSpinner.setVisibility(View.VISIBLE);
        }

        // Créer un callback pour sauvegarder l'image quand elle sera chargée
        GoogleMapsScraper.ImageCallback imageCallback = bitmap -> {
            // Store the image in the BarData object
            if (bitmap != null) {
                barData.setImage(bitmap);
                // Hide the spinner when image is loaded
                if (imageSpinner != null) {
                    imageSpinner.setVisibility(View.GONE);
                }
            }
        };

        // Charge l'image si elle n'a pas été préchargée
        GoogleMapsScraper.loadBarImage(barData.getName(), latitude, longitude, imageView, imageCallback);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        GoogleMapsScraper.shutdown();
    }

    private void saveDatabase(){
        //Add bars to Database
        Log.d("DATABASE_DEBUG", "Début saveDatabase()");

        AppDatabase appDatabase = Room.databaseBuilder(
                        requireContext(),
                        AppDatabase.class,
                        "barathon_database"
                ).allowMainThreadQueries()
                .fallbackToDestructiveMigration() // Ajoutez cette ligne
                .build();
        // Vérifier si la BDD est accessible
        int barCount = appDatabase.barDao().getAllBars().size();
        Log.d("DATABASE_DEBUG", "Bars existants: " + barCount);


        for (BarData barData: barDataList) {
            // Vérifier si l'adresse existe déjà
            Adresse existingAdresse = appDatabase.adresseDao().findByAttributes(
                    barData.city, barData.street, Integer.parseInt(barData.houseNumber), Integer.parseInt(barData.postcode), barData.country);
            long adresseId;
            if (existingAdresse != null) {
                adresseId = existingAdresse.id;
                Log.d("DATABASE_DEBUG", "Adresse existante trouvée: " + existingAdresse.id);
            }
            else {
                Adresse adresse = new Adresse();
                adresse.ville = barData.city;
                adresse.codePostal = Integer.parseInt(barData.postcode);
                adresse.rue = barData.street;
                adresse.numero = Integer.parseInt(barData.houseNumber);
                adresse.pays = barData.country;
                // Insérer l'adresse et récupérer son ID
                adresseId = appDatabase.adresseDao().insert(adresse);
                Log.d("DATABASE_DEBUG", "Nouvelle adresse insérée: " + adresseId);
            }

            // Vérifier si le bar existe déjà
            Bar existingBar = appDatabase.barDao().findByNameAndAddress(barData.name, (int) adresseId);

            if (existingBar != null) {
                Log.d("DATABASE_DEBUG", "Bar existant trouvé: " + existingBar.nom);
                continue; // Passer à la prochaine itération si le bar existe déjà
            }
            Bar bar = new Bar();
            bar.nom = barData.name;
            bar.adresseID = (int)adresseId;
            if (barData.getImage() != null) {
                bar.image = Converters.fromBitmap(barData.getImage());
                bar.image_url = barData.getImageUrl();
            }
            // Insérer le bar
            appDatabase.barDao().insert(bar);
        }
    }

    private void saveHistorique() {
        AppDatabase appDatabase = Room.databaseBuilder(
                        requireContext(),
                        AppDatabase.class,
                        "barathon_database"
                ).allowMainThreadQueries()
                .fallbackToDestructiveMigration() // Ajoutez cette ligne
                .build();

        // Vérifier si la BDD est accessible
        int historiqueCount = appDatabase.historiqueDao().getAllHistoriques().size();
        Log.d("DATABASE_DEBUG", "Historique existants: " + historiqueCount);
        if (selectedBarIndex != -1){
            int actualBarIndex = selectedBarIndex % barDataList.size();
            String barName = barDataList.get(actualBarIndex).getName();
            // Chercher l'ID de ce bar dans la base de données
            Bar selectedBar = appDatabase.barDao().findByName(barName);
            if (selectedBar != null){
                Historique historique = new Historique();
                historique.barID = selectedBar.id;
                historique.date = new java.sql.Timestamp(System.currentTimeMillis());
                // Insérer l'historique
                appDatabase.historiqueDao().insert(historique);
            }
            else {
                Log.d("DATABASE_DEBUG", "Bar non trouvé dans la base de données: " + barName);
            }
        }
    }

    private String getAddressFromCoordinates(double latitude, double longitude) {
        Geocoder geocoder = new Geocoder(getContext(), Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                city_ = address.getLocality();
                street_ = address.getThoroughfare();
                houseNumber_ = address.getSubThoroughfare();
                postcode_ = address.getPostalCode();
                country_ = address.getCountryName();
                return String.format("%s %s, %s %s", houseNumber_ != null ? houseNumber_ : "",
                        street_ != null ? street_ : "", postcode_ != null ? postcode_ : "", city_ != null ? city_ : "").trim();
            }
        } catch (Exception e) {
            Log.e("Geocoder", "Erreur lors de la récupération de l'adresse : " + e.getMessage());
        }
        return "Adresse inconnue";
    }

    private void resetDatabase() {
        Log.d("DATABASE_DEBUG", "Début de la réinitialisation de la base de données");

        try {
            AppDatabase appDatabase = Room.databaseBuilder(
                    requireContext(),
                    AppDatabase.class,
                    "barathon_database"
            ).allowMainThreadQueries()
                    .fallbackToDestructiveMigration() // Ajoutez cette ligne
                    .build();

            // Ordre important : d'abord les tables qui ont des clés étrangères
            Log.d("DATABASE_DEBUG", "Suppression des bars...");
            appDatabase.barDao().deleteAllBars();

            Log.d("DATABASE_DEBUG", "Suppression des adresses...");
            appDatabase.adresseDao().deleteAllAdresses();

            Log.d("DATABASE_DEBUG", "Suppression de l'historique...");
            appDatabase.historiqueDao().deleteAllHistoriques();

            // Vérifier que la base est vide
            int barCount = appDatabase.barDao().getAllBars().size();
            int adresseCount = appDatabase.adresseDao().getAllAdresses().size();

            Log.d("DATABASE_DEBUG", "Réinitialisation terminée. Bars: " + barCount + ", Adresses: " + adresseCount);
        } catch (Exception e) {
            Log.e("DATABASE_DEBUG", "Erreur lors de la réinitialisation: " + e.getMessage(), e);
        }
    }

    /**
     * Helper class to hold bar data
     */
    private static class BarData {
        private String name;
        private String distance;
        private String address;
        private Bitmap image;
        private String imageUrl;
        private String city;
        private String houseNumber;
        private String postcode;
        private String street;

        private String country;

        public BarData(String name, String distance) {
            this(name, distance, "");
        }

        public BarData(String name, String distance, String address, String city, String houseNumber, String postcode, String street, String country) {
            this.name = name;
            this.distance = distance;
            this.address = address;
            this.city = city;
            this.houseNumber = houseNumber;
            this.postcode = postcode;
            this.street = street;
            this.image = null;
            this.imageUrl = null;
            this.country = country;
        }

        public BarData(String name, String distance, String address) {
            this.name = name;
            this.distance = distance;
            this.address = address;
            this.image = null;
            this.imageUrl = null;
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

        public Bitmap getImage() {
            return image;
        }

        public void setImage(Bitmap image) {
            this.image = image;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }
    }
}