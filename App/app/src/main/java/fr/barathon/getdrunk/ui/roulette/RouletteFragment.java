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
import androidx.core.content.ContextCompat;
import android.Manifest;
import fr.barathon.getdrunk.OverpassResponse;
import fr.barathon.getdrunk.OverpassService;
import android.util.Log;
import android.content.pm.PackageManager;

import fr.barathon.getdrunk.R;
import fr.barathon.getdrunk.databinding.FragmentRouletteBinding;

public class RouletteFragment extends Fragment {
    private FusedLocationProviderClient fusedLocationClient;
    private double latitude;
    private double longitude;

    private static final String BASE_URL = "https://overpass-api.de/";
    private static final String QUERY_TEMPLATE = "[out:json];(node[\"amenity\"=\"bar\"](around:1000,%f,%f););out body;";
    private static final int REQUEST_LOCATION_PERMISSION = 1;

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
        //Géolocalisation de l'utilisateur
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this.getActivity());

        // Vérifier si la permission est accordée
        if (ContextCompat.checkSelfPermission(this.getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            // Si la permission est accordée, récupérer la localisation
            getLastLocation();
        } else {
            // Si la permission n'est pas accordée, demander la permission
            ActivityCompat.requestPermissions(this.getActivity(), new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION_PERMISSION);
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
        String query = String.format(QUERY_TEMPLATE, latitude, longitude);

        // Effectuer la requête
        service.getNearbyBars(query).enqueue(new Callback<OverpassResponse>() {
            @Override
            public void onResponse(Call<OverpassResponse> call, Response<OverpassResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Afficher la réponse dans le log
                    Log.d("Overpass", "Réponse réussie :");
                    for (OverpassResponse.Element element : response.body().elements) {
                        if (element.amenity != null && element.amenity.equals("bar")) {
                            // Affichage des informations sur les bars dans le Log
                            Log.d("Overpass", "Bar trouvé : " + element.name + " à " +
                                    "Lat: " + element.lat + ", Lon: " + element.lon);
                        }
                    }
                } else {
                    Log.e("Overpass", "Erreur dans la réponse");
                }
            }

            @Override
            public void onFailure(Call<OverpassResponse> call, Throwable t) {
                Log.e("Overpass", "Erreur réseau : " + t.getMessage());
            }
        });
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
        if (ActivityCompat.checkSelfPermission(this.getActivity(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this.getActivity(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // TODO: Consider calling
            //    ActivityCompat#requestPermissions
            // here to request the missing permissions, and then overriding
            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
            //                                          int[] grantResults)
            // to handle the case where the user grants the permission. See the documentation
            // for ActivityCompat#requestPermissions for more details.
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