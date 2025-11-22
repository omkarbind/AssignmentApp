package com.om.assignmentapp.network;

import com.google.gson.annotations.SerializedName;
import com.om.assignmentapp.model.Stop;
import java.util.List;

public class ResponseStops {
    public String description;
    public String message;
    public String status;
    public List<Stop> stops;
}
