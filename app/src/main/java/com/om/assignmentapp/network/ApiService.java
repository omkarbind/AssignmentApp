package com.om.assignmentapp.network;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;

public interface ApiService {

        @GET("bus_stops.json")
        Call<ResponseStops> getBusStops();

        @GET("metro_stops.json")
        Call<ResponseStops> getMetroStops();

        @GET("bus_stops.json")
        Call<ResponseBody> getBusStopsRaw();
        @GET("metro_stops.json")
        Call<ResponseBody> getMetroStopsRaw();
}

