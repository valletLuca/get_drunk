/*
© 2025 Barathoniens. Tous droits réservés.
Ce fichier fait partie d'un projet académique et ne peut être utilisé, modifié ou diffusé sans autorisation.
*/
package fr.barathon.getdrunk.ui.roulette;

// Imports Android core
import android.Manifest;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

// Imports AndroidX
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.room.Room;

// Google Play Services
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.slider.RangeSlider;

// Application modules
import fr.barathon.getdrunk.OverpassResponse;
import fr.barathon.getdrunk.OverpassService;
import fr.barathon.getdrunk.R;
import fr.barathon.getdrunk.data.AppDatabase;
import fr.barathon.getdrunk.data.Converters;
import fr.barathon.getdrunk.databinding.FragmentRouletteBinding;
import fr.barathon.getdrunk.model.Adresse;
import fr.barathon.getdrunk.model.Bar;
import fr.barathon.getdrunk.model.Historique;
import fr.barathon.getdrunk.network.GoogleMapsScraper;

// Retrofit pour les requêtes réseau
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

// Java utils
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Fragment principal pour la fonctionnalité de roulette de bars.
 * Permet de trouver des bars proches de l'utilisateur et d'en sélectionner un
 * aléatoirement avec une animation de type roulette.
 */
public class RouletteFragment extends Fragment implements RouletteAnimationHelper.OnAnimationCompleteListener {
    // region Variables: Localisation
    private FusedLocationProviderClient fusedLocationClient;
    private double latitude;
    private double longitude;
    private String city_;
    private String houseNumber_;
    private String postcode_;
    private String street_;
    private String country_;
    // endregion

    // region Variables: Constantes
    private static final String TAG = "RouletteFragment";
    private static final String BASE_URL = "https://overpass-api.de/";
    private static final int REQUEST_LOCATION_PERMISSION = 1;
    private static final int MAX_BARS = 10; // Nombre maximum de bars à afficher
    private static final int CARD_WIDTH = 120; // Largeur de chaque carte de bar en dp
    // endregion

    // region Variables: Animation
    private static final int ANIMATION_CYCLES = 5; // Nombre de cycles complets avant de ralentir
    private static final int ANIMATION_DURATION = 8000; // Durée totale de l'animation en ms
    private static final int ANIMATION_STAGE_1_DURATION = 2000; // Durée de la phase rapide
    private static final float DECELERATION_FACTOR = 5.5f; // Plus élevé = arrêt plus abrupt
    private boolean isAnimating = false;
    private int selectedBarIndex = -1;
    private Handler handler = new Handler(Looper.getMainLooper());
    // endregion

    // region Variables: UI
    private FragmentRouletteBinding binding;
    private LinearLayout barsContainer;
    private HorizontalScrollView horizontalScrollView;
    private ProgressBar loadingSpinner;
    private int maximumDistance;
    private List<BarData> barDataList = new ArrayList<>();
    private List<View> barViews = new ArrayList<>();
    private Random random = new Random();

    private RouletteViewModel rouletteViewModel;
    // endregion

    // region Variables: Helpers
    private RouletteAnimationHelper animationHelper;
    private BarDatabaseHelper databaseHelper;
    // endregion

    // region Méthodes de cycle de vie
    /**
     * Crée la vue du fragment
     */
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        // Initialiser le ViewModel
        rouletteViewModel = new ViewModelProvider(requireActivity()).get(RouletteViewModel.class);

        // Initialiser le binding
        binding = FragmentRouletteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    /**
     * Appelée après que la vue ait été créée
     * Initialise les éléments d'UI et les listeners
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialisation des helpers
        databaseHelper = new BarDatabaseHelper(requireContext());

        // Initialisation des vues et composants
        initViews(view);
        setupDistanceSlider(view);

        // Vérifier s'il s'agit du premier lancement
        checkFirstLaunch();

        // Initialiser la géolocalisation
        initLocationClient();

        FloatingActionButton fab = binding.fabParametre;
        fab.setOnClickListener(v -> {
            NavController navController = Navigation.findNavController(requireView());
            navController.navigate(R.id.action_navigation_roulette_to_parametres);
        });
    }

    /**
     * Nettoyage lors de la destruction de la vue
     */
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /**
     * Nettoyage lors de la destruction du fragment
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        GoogleMapsScraper.shutdown();
    }
    // endregion

    // region Méthodes d'initialisation
    /**
     * Initialise les références aux vues principales
     */
    private void initViews(View view) {
        // Récupérer les références aux vues
        barsContainer = view.findViewById(R.id.barsContainer);
        horizontalScrollView = view.findViewById(R.id.horizontalScrollView);
        loadingSpinner = view.findViewById(R.id.loadingSpinner);

        // Afficher le spinner et cacher le scrollView initialement
        loadingSpinner.setVisibility(View.VISIBLE);
        horizontalScrollView.setVisibility(View.GONE);

        // Initialiser avec des données de démo pour assurer l'affichage
        initializeDemoData();
        updateBarCardsUI();

        // Initialiser le helper d'animation
        animationHelper = new RouletteAnimationHelper(
                horizontalScrollView,
                barDataList,
                barViews,
                CARD_WIDTH,
                handler,
                this);

        // Configurer le bouton de tirage
        view.findViewById(R.id.btnDraw).setOnClickListener(v -> {
            databaseHelper.saveBars(barDataList);
            if (!animationHelper.isAnimating()) {
                if (animationHelper.startRouletteAnimation()) {
                    binding.btnDraw.setEnabled(false);
                }
            }
        });
    }

    /**
     * Configure le slider de distance
     */
    private void setupDistanceSlider(View view) {
        // Récupérer la distance maximale depuis le ViewModel (en km)
        float savedMaxDistance = rouletteViewModel.getMaxDistanceValue();
        this.maximumDistance = (int)(savedMaxDistance * 1000); // Conversion en mètres

        // Configurer le slider
        RangeSlider maxDistanceSlider = view.findViewById(R.id.sliderDistance);
        maxDistanceSlider.setValueFrom(0);
        maxDistanceSlider.setValueTo(10);
        maxDistanceSlider.setStepSize(0.1f);
        maxDistanceSlider.setValues(new ArrayList<>(List.of(savedMaxDistance))); // Utiliser la valeur sauvegardée

        // Configurer le texte de distance
        TextView tvDistance = view.findViewById(R.id.tvDistance);
        tvDistance.setText(String.format(Locale.getDefault(), "Distance maximum: %.1f km", savedMaxDistance));

        // Configurer le formateur d'étiquette
        maxDistanceSlider.setLabelFormatter(value -> String.format(Locale.getDefault(), "%.1f km", value));

        // Configurer les écouteurs de toucher
        maxDistanceSlider.addOnSliderTouchListener(new RangeSlider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull RangeSlider slider) {
                // Non utilisé mais requis par l'interface
            }

            @Override
            public void onStopTrackingTouch(@NonNull RangeSlider slider) {
                // Convertir la valeur du slider en mètres
                float distanceKm = slider.getValues().get(0);
                maximumDistance = (int) (distanceKm * 1000);
                Log.d(TAG, "Distance max: " + maximumDistance + " mètres");

                // Sauvegarder dans le ViewModel
                rouletteViewModel.setMaxDistance(distanceKm);

                // Mettre à jour l'UI
                tvDistance.setText(
                        String.format(Locale.getDefault(), "Distance maximum: %.1f km", distanceKm));

                // Recharger les bars avec la nouvelle distance
                getLastLocation();
            }
        });
    }

    /**
     * Vérifie s'il s'agit du premier lancement et affiche l'avertissement
     */
    private void checkFirstLaunch() {
        boolean isFirstLaunch = requireContext()
                .getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
                .getBoolean("is_first_launch", true);

        if (isFirstLaunch) {
            showWarningBottomSheet();
        }
    }

    /**
     * Initialise le client de localisation
     */
    private void initLocationClient() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        // Vérifier si la permission est accordée
        if (ContextCompat.checkSelfPermission(requireActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            // Si la permission est accordée, récupérer la localisation
            getLastLocation();
        } else {
            // Si la permission n'est pas accordée, demander la permission
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[] { Manifest.permission.ACCESS_FINE_LOCATION }, REQUEST_LOCATION_PERMISSION);
        }
    }
    // endregion

    // region Géolocalisation et chargement des bars
    /**
     * Récupère la dernière position connue de l'utilisateur
     */
    private void getLastLocation() {
        // Vérifier les permissions
        if (ActivityCompat.checkSelfPermission(requireActivity(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(requireActivity(),
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Permissions de localisation non accordées");
            return;
        }

        // Afficher le spinner pendant le chargement
        showLoadingState(true);

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(requireActivity(), new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        if (location != null) {
                            // Localisation trouvée
                            latitude = location.getLatitude();
                            longitude = location.getLongitude();
                            Log.d(TAG, "Localisation: Latitude: " + latitude + ", Longitude: " + longitude);

                            // Charger les bars avec la position actuelle
                            loadBarsFromLocation();
                        } else {
                            // Localisation non disponible, utiliser une position par défaut
                            Log.e(TAG, "La localisation est introuvable, utilisation des coordonnées de Paris");
                            latitude = 48.8566; // Paris latitude
                            longitude = 2.3522; // Paris longitude
                            loadBarsFromLocation();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Erreur lors de la récupération de la localisation: " + e.getMessage());
                    // Utiliser une position par défaut en cas d'échec
                    latitude = 48.8566;
                    longitude = 2.3522;
                    loadBarsFromLocation();
                });
    }

    /**
     * Charge les bars à proximité de la position de l'utilisateur
     */
    private void loadBarsFromLocation() {
        // S'assurer que nous sommes en mode de chargement
        showLoadingState(true);

        // Créer l'instance Retrofit
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        // Créer le service API
        OverpassService service = retrofit.create(OverpassService.class);

        // Créer la requête pour obtenir les bars à proximité
        String query = String.format(Locale.US,
                "[out:json];node[amenity~\"bar|cafe|nightclub|biergarten\"](around:%d,%f,%f);out;",
                maximumDistance, latitude, longitude);

        Log.d(TAG, "Requête Overpass: " + query);

        // Effectuer la requête
        service.getNearbyBars(query).enqueue(new Callback<OverpassResponse>() {
            @Override
            public void onResponse(Call<OverpassResponse> call, Response<OverpassResponse> response) {
                processOverpassResponse(response);
            }

            @Override
            public void onFailure(Call<OverpassResponse> call, Throwable t) {
                Log.e(TAG, "Erreur lors de la récupération des bars: " + t.getMessage());
                showErrorState();
            }
        });
    }

    /**
     * Traite la réponse de l'API Overpass
     */
    private void processOverpassResponse(Response<OverpassResponse> response) {
        if (response.isSuccessful() && response.body() != null && response.body().elements != null) {
            // Vider les données précédentes
            barDataList.clear();

            // Liste pour collecter tous les noms de bars
            List<String> barNames = new ArrayList<>();

            // Récuperer tous les bars de l'historique depuis HistoriqueDAO

            AppDatabase database = Room.databaseBuilder(
                    requireContext(),
                    AppDatabase.class,
                    "barathon_database")
                    .allowMainThreadQueries()
                    .fallbackToDestructiveMigration()
                    .build();

            // Récupérer les bars de l'historique
            List<Historique> historiques = database.historiqueDao().getAllHistoriques();
            List<String> historiqueBarsNames = historiques.stream()
                    .map(historique -> {
                        Bar bar = database.barDao().getBarById(historique.barID);
                        return bar != null ? bar.nom : null;
                    })
                    .filter(name -> name != null)
                    .collect(Collectors.toList());

            // Traiter les éléments et ajouter les bars à la liste
            for (OverpassResponse.Element element : response.body().elements) {
                if(historiqueBarsNames.contains(element.tags.get("name"))) {
                    Log.d(TAG, "Bar déjà dans l'historique: " + element.tags.get("name"));
                    continue; // Ignorer les bars déjà dans l'historique
                }
                if (isValidBarElement(element) && barDataList.size() < MAX_BARS) {
                    addBarFromElement(element, barNames);
                }
            }

            // Si aucun résultat, ajouter des données de démo
            if (barDataList.isEmpty()) {
                handleEmptyResults(barNames);
            }

            // Précharger les images en parallèle
            GoogleMapsScraper.preloadBarImages(barNames, latitude, longitude);
            Log.d(TAG, "Préchargement de " + barNames.size() + " images démarré");

            // Mettre à jour l'interface utilisateur
            updateUIAfterLoading();

        } else {
            // Erreur dans la réponse
            handleResponseError(response);
        }
    }

    /**
     * Vérifie si un élément est un bar valide
     */
    private boolean isValidBarElement(OverpassResponse.Element element) {
        return element.tags != null
                && element.tags.get("amenity") != null
                && element.tags.get("name") != null;
    }

    /**
     * Ajoute un bar à partir d'un élément Overpass
     */
    private void addBarFromElement(OverpassResponse.Element element, List<String> barNames) {
        String name = element.tags.get("name");
        Log.d(TAG, element.tags.get("amenity").toUpperCase() + " trouvé: " +
                name + " à Lat: " + element.lat + ", Lon: " + element.lon);

        // Calculer la distance
        double distance = calculateDistance(latitude, longitude, element.lat, element.lon);
        String distanceString = String.format(Locale.getDefault(), "%.0f m", distance);

        // Récupérer l'adresse
        String address = getAddressFromCoordinates(element.lat, element.lon);

        // Créer une nouvelle instance de BarData
        BarData barData = new BarData(name, distanceString, address, city_, houseNumber_, postcode_, street_, country_);

        // Ajouter le bar à la liste
        barDataList.add(barData);

        // Collecter le nom pour le préchargement des images
        barNames.add(name);
    }

    /**
     * Gère le cas où aucun résultat n'est trouvé
     */
    private void handleEmptyResults(List<String> barNames) {
        Log.d(TAG, "Aucun bar trouvé, utilisation des données de démo");
        initializeDemoData();

        // Collecter les noms des bars de démonstration
        barNames.clear();
        for (BarData barData : barDataList) {
            barNames.add(barData.getName());
        }
    }

    /**
     * Met à jour l'interface après le chargement des données
     */
    private void updateUIAfterLoading() {
        if (isAdded() && getActivity() != null) {
            requireActivity().runOnUiThread(() -> {
                updateBarCardsUI();
                showLoadingState(false);
            });
        }
    }

    /**
     * Gère les erreurs de réponse API
     */
    private void handleResponseError(Response<OverpassResponse> response) {
        Log.e(TAG, "Erreur dans la réponse Overpass");
        if (response.code() > 0) {
            Log.e(TAG, "Code d'erreur: " + response.code());
        }
        showErrorState();
    }

    /**
     * Affiche l'état d'erreur et tente de recharger
     */
    private void showErrorState() {
        if (getActivity() != null && isAdded()) {
            requireActivity().runOnUiThread(() -> {
                showLoadingState(false);
                // Éventuellement afficher un message d'erreur ici

                // Tentative de rechargement
                if (getView() != null) {
                    initViews(getView());
                }
            });
        }
    }

    /**
     * Active ou désactive l'état de chargement
     */
    private void showLoadingState(boolean isLoading) {
        if (loadingSpinner != null && horizontalScrollView != null) {
            loadingSpinner.setVisibility(isLoading ? View.VISIBLE : View.GONE);
            horizontalScrollView.setVisibility(isLoading ? View.GONE : View.VISIBLE);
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
     * Récupère l'adresse à partir de coordonnées géographiques
     */
    private String getAddressFromCoordinates(double latitude, double longitude) {
        Geocoder geocoder = new Geocoder(getContext(), Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                extractAddressComponents(address);
                return formatAddress(address);
            }
        } catch (Exception e) {
            Log.e(TAG, "Erreur lors de la récupération de l'adresse: " + e.getMessage());
        }
        return "Adresse inconnue";
    }

    /**
     * Extrait les composants d'une adresse
     */
    private void extractAddressComponents(Address address) {
        city_ = address.getLocality();
        street_ = address.getThoroughfare();
        houseNumber_ = address.getSubThoroughfare();
        postcode_ = address.getPostalCode();
        country_ = address.getCountryName();
    }

    /**
     * Formate une adresse pour l'affichage
     */
    private String formatAddress(Address address) {
        return String.format("%s %s, %s %s",
                houseNumber_ != null ? houseNumber_ : "",
                street_ != null ? street_ : "",
                postcode_ != null ? postcode_ : "",
                city_ != null ? city_ : "").trim();
    }
    // endregion

    // region UI et Bar cards
    /**
     * Recharge les bars avec les dernières données de localisation
     */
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
            databaseHelper.saveBars(barDataList);
            if (!animationHelper.isAnimating()) {
                if (animationHelper.startRouletteAnimation()) {
                    binding.btnDraw.setEnabled(false);
                }
            }
        });

        // Reload the list of bars with the current location
        if (latitude != 0 && longitude != 0) {
            populateBarList();
        }
    }

    /**
     * Charge les bars à partir de la localisation actuelle et met à jour l'UI
     */
    private void populateBarList() {
        // Vider la liste précédente
        barDataList.clear();
        barsContainer.removeAllViews();
        barViews.clear();

        // Montrer l'état de chargement
        showLoadingState(true);

        // Charger les bars à partir de la localisation
        loadBarsFromLocation();
    }

    /**
     * Initialise des données de démonstration
     */
    private void initializeDemoData() {
        // Vider la liste actuelle
        barDataList.clear();

        // Ajouter des bars de démo (si nécessaire)
        barDataList.add(new BarData("Bar de Démo 1", "300 m", "123 Rue Demo, 75000 Paris"));
        barDataList.add(new BarData("Bar de Démo 2", "450 m", "456 Rue Example, 75000 Paris"));
        barDataList.add(new BarData("Bar de Démo 3", "600 m", "789 Rue Sample, 75000 Paris"));
    }

    /**
     * Met à jour l'interface utilisateur avec les cartes de bar
     */
    private void updateBarCardsUI() {
        if (barsContainer == null)
            return;

        // Vider les vues existantes
        barsContainer.removeAllViews();
        barViews.clear();

        // Cacher le spinner si des données sont disponibles
        if (loadingSpinner != null && barDataList.size() > 0) {
            showLoadingState(false);
        }

        // Créer une copie pour l'animation (répéter pour effet de défilement infini)
        List<BarData> animationList = createAnimationList();

        // Ajouter les cartes de bar au conteneur
        addBarCardsToContainer(animationList);

        // S'assurer que le défilement horizontal est à la position 0
        horizontalScrollView.scrollTo(0, 0);

        // Mettre à jour le helper d'animation avec les nouvelles listes
        if (animationHelper != null) {
            animationHelper = new RouletteAnimationHelper(
                    horizontalScrollView,
                    barDataList,
                    barViews,
                    CARD_WIDTH,
                    handler,
                    this);
        }
    }

    /**
     * Crée une liste de bars répétée pour l'animation
     */
    private List<BarData> createAnimationList() {
        List<BarData> animationList = new ArrayList<>();

        // Répéter les mêmes bars plusieurs fois pour créer l'illusion de défilement
        // infini
        final int REPEAT_COUNT = 10;
        for (int i = 0; i < REPEAT_COUNT; i++) {
            animationList.addAll(barDataList);
        }

        return animationList;
    }

    /**
     * Ajoute les cartes de bar au conteneur
     */
    private void addBarCardsToContainer(List<BarData> barList) {
        LayoutInflater inflater = LayoutInflater.from(getContext());

        for (BarData barData : barList) {
            // Inflater la vue de carte
            View barView = inflater.inflate(R.layout.bar_roulette_card, barsContainer, false);

            // Configurer les vues avec les données du bar
            setupBarCardView(barView, barData);

            // Stocker la vue pour référence ultérieure
            barViews.add(barView);

            // Ajouter la vue de bar au conteneur
            barsContainer.addView(barView);
        }
    }

    /**
     * Configure une vue de carte de bar avec les données
     */
    private void setupBarCardView(View barView, BarData barData) {
        TextView nameTextView = barView.findViewById(R.id.tvBarName);
        TextView distanceTextView = barView.findViewById(R.id.tvBarDistance);
        ImageView barImageView = barView.findViewById(R.id.ivBarImage);

        nameTextView.setText(barData.getName());
        distanceTextView.setText(barData.getDistance());

        // Charger l'image depuis Google Maps
        updateBarCardWithImage(barImageView, barData);
    }

    /**
     * Met à jour la carte de bar avec l'image
     */
    private void updateBarCardWithImage(ImageView imageView, BarData barData) {
        // Récupérer la vue parent et le spinner
        View parent = (View) imageView.getParent();
        ProgressBar imageSpinner = parent.findViewById(R.id.imageLoadingSpinner);

        // Cas 1: L'image est déjà chargée
        if (barData.getImage() != null) {
            imageView.setImageBitmap(barData.getImage());
            if (imageSpinner != null) {
                imageSpinner.setVisibility(View.GONE);
            }
            return;
        }

        // Cas 2: L'image est dans le cache
        Bitmap cachedImage = GoogleMapsScraper.getCachedImage(barData.getName());
        if (cachedImage != null) {
            barData.setImage(cachedImage);
            imageView.setImageBitmap(cachedImage);
            if (imageSpinner != null) {
                imageSpinner.setVisibility(View.GONE);
            }
            return;
        }

        // Cas 3: Chercher l'image dans la base de données
        tryLoadImageFromDatabase(imageView, imageSpinner, barData);
    }

    /**
     * Tente de charger l'image du bar depuis la base de données
     */
    private void tryLoadImageFromDatabase(ImageView imageView, ProgressBar imageSpinner, BarData barData) {
        Bar existingBar = databaseHelper.findBarByNameAndCity(barData.getName(), barData.city);

        if (existingBar != null) {
            Log.d(TAG, "Bar existant trouvé: " + existingBar.nom);
            // Image trouvée dans la BDD
            imageView.setImageBitmap(barData.getImage());
            Log.d(TAG, "Utilisation de l'image présente dans la BDD");

            if (imageSpinner != null) {
                imageSpinner.setVisibility(View.GONE);
            }
            return;
        }

        Log.d(TAG, "Aucune image trouvée pour le bar: " + barData.getName());

        // Cas 4: Aucune image trouvée, charger depuis Google Maps
        loadImageFromGoogleMaps(imageView, imageSpinner, barData);
    }

    /**
     * Charge l'image du bar depuis Google Maps
     */
    private void loadImageFromGoogleMaps(ImageView imageView, ProgressBar imageSpinner, BarData barData) {
        // Placer une image placeholder en attendant
        imageView.setImageResource(R.drawable.ic_bar_placeholder);

        // Afficher le spinner pendant le chargement
        if (imageSpinner != null) {
            imageSpinner.setVisibility(View.VISIBLE);
        }

        // Créer un callback pour sauvegarder l'image quand elle sera chargée
        GoogleMapsScraper.ImageCallback imageCallback = bitmap -> {
            if (bitmap != null) {
                barData.setImage(bitmap);
                if (imageSpinner != null) {
                    imageSpinner.setVisibility(View.GONE);
                }
            }
        };

        // Charger l'image si elle n'a pas été préchargée
        GoogleMapsScraper.loadBarImage(barData.getName(), latitude, longitude, imageView, imageCallback);
    }
    // endregion

    // region Interface pour RouletteAnimationHelper.OnAnimationCompleteListener
    /**
     * Appelée quand un bar est sélectionné par l'animation
     */
    @Override
    public void onAnimationComplete(int barIndex) {
        // Réactiver le bouton
        binding.btnDraw.setEnabled(true);

        // Afficher la popup avec le bar sélectionné
        showBarResultDialog(barIndex);

        // Sauvegarder l'historique
        databaseHelper.saveHistorique(barIndex, barDataList);
        // Reload la liste des bars
        populateBarList();
    }

    /**
     * Appelée pour mettre en évidence un bar
     */
    @Override
    public void onHighlightBar(int barIndex) {
        if (barIndex >= 0 && barIndex < barViews.size()) {
            View selectedView = barViews.get(barIndex);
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
    // endregion

    /**
     * Affiche la boîte de dialogue avec le bar sélectionné
     */
    private void showBarResultDialog(int barIndex) {
        if (barIndex >= 0 && barIndex < barDataList.size()) {
            BarData selectedBar = barDataList.get(barIndex);

            // Créer et afficher la boîte de dialogue
            BarResultDialog dialog = BarResultDialog.newInstance(
                    selectedBar.getName(),
                    selectedBar.getDistance(),
                    selectedBar.getAddress(),
                    5.0f, // Note par défaut
                    selectedBar.getImage());

            dialog.show(getChildFragmentManager(), "BarResultDialog");
        }
    }

    /**
     * Affiche la boîte de dialogue d'avertissement
     */
    private void showWarningBottomSheet() {
        WarningBottomSheetDialog bottomSheet = WarningBottomSheetDialog.newInstance();
        bottomSheet.show(getChildFragmentManager(), "WarningBottomSheet");
    }
}