package com.om.assignmentapp.repository;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;
import com.om.assignmentapp.model.Stop;
import com.om.assignmentapp.network.ApiService;
import com.om.assignmentapp.network.RetrofitClient;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StopRepository {

    private final List<Stop> allStops = new ArrayList<>();
    private final ApiService api = RetrofitClient.getApi();
    private final Gson gson = new GsonBuilder().setLenient().create();

    public interface CallbackListener {
        void onSuccess(List<Stop> stops);
        void onError(Throwable t);
    }

    public void fetchStops(final CallbackListener listener) {
        allStops.clear();
        final AtomicInteger pending = new AtomicInteger(2);
        final boolean[] gotData = {false};

        fetchSingle(api.getBusStopsRaw(), "Bus", pending, listener, gotData);
        fetchSingle(api.getMetroStopsRaw(), "Metro", pending, listener, gotData);
    }

    private void fetchSingle(Call<ResponseBody> call, String typeName,
                             AtomicInteger pending, CallbackListener listener, boolean[] gotData) {
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> res) {
                try {
                    if (res.body() != null) {
                        String raw = res.body().string();
                        List<Stop> stops = parseJsonLenient(raw);
                        if (!stops.isEmpty()) {
                            allStops.addAll(stops);
                            gotData[0] = true;
                        }
                    } else {
                        Log.e("Repository", typeName + " body null");
                    }
                } catch (Exception e) {
                    Log.e("Repository", typeName + " parse failed", e);
                }
                checkDone(pending, listener, gotData[0]);
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Log.e("Repository", typeName + " API failed", t);
                checkDone(pending, listener, gotData[0]);
            }
        });
    }

    private void checkDone(AtomicInteger pending, CallbackListener listener, boolean gotData) {
        if (pending.decrementAndGet() == 0) {
            if (gotData) listener.onSuccess(new ArrayList<>(allStops));
            else listener.onError(new Throwable("Both APIs failed."));
        }
    }

    /**
     * Lenient JSON parsing: skips any broken stops without crashing
     */
    private List<Stop> parseJsonLenient(String raw) {
        List<Stop> result = new ArrayList<>();
        try {
            JsonReader reader = new JsonReader(new StringReader(raw));
            reader.setLenient(true);

            reader.beginObject();
            while (reader.hasNext()) {
                String name = reader.nextName();
                if ("stops".equals(name)) {
                    reader.beginArray();
                    while (reader.hasNext()) {
                        try {
                            Stop s = gson.fromJson(reader, Stop.class);
                            normalizeStop(s);
                            result.add(s);
                        } catch (Exception e) {
                            Log.e("Repository", "Skipping broken stop", e);
                            reader.skipValue(); // skip malformed stop
                        }
                    }
                    reader.endArray();
                } else {
                    reader.skipValue();
                }
            }
            reader.endObject();
        } catch (Exception e) {
            Log.e("Repository", "Fatal JSON parse error", e);
        }
        return result;
    }

    private void normalizeStop(Stop s) {
        if (s.getType() == null) s.setType("unknown");
        if (s.getType().equalsIgnoreCase("bus") || s.getType().equalsIgnoreCase("BUS STOP"))
            s.setType("bus");
        if (s.getType().equalsIgnoreCase("metro"))
            s.setType("metro");
        if (s.getId() == null || s.getId().trim().isEmpty())
            s.setId(String.valueOf(System.identityHashCode(s)));
    }
}
