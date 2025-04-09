package fr.barathon.getdrunk;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface OverpassService {
    @GET("api/interpreter")
    Call<OverpassResponse> getNearbyBars(@Query("data") String query);
}
