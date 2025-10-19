package com.dumptruck;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.*;

public class DumpTruckSimulation {
    private int numTrucks, numLoaders, numScales;
    private int stopTime;
    private int[] initialState; // [LQ, L, WQ, W]
    private List<Integer> loaderQueue, scaleQueue, loader, scale, travel;
    private List<int[]> fel; // [eventType, time, truckId] (0=ALQ, 1=EL, 2=EW)
    private int bl, bs;
    private List<JSONObject> simulationTable;
    private List<int[]> timeTable; // [truckId, loadDigit, loadTime, weighDigit, weighTime, travelDigit, travelTime]
    private Random rand;

    public DumpTruckSimulation(int numTrucks, int numLoaders, int numScales, int stopTime,
                               int[] initialState, List<Integer> loaderQueue, List<Integer> scaleQueue,
                               List<Integer> loader, List<Integer> scale, List<Integer> travel) {
        this.numTrucks = numTrucks;
        this.numLoaders = numLoaders;
        this.numScales = numScales;
        this.stopTime = stopTime;
        this.initialState = initialState.clone();
        this.loaderQueue = new ArrayList<>(loaderQueue);
        this.scaleQueue = new ArrayList<>(scaleQueue);
        this.loader = new ArrayList<>(loader);
        this.scale = new ArrayList<>(scale);
        this.travel = new ArrayList<>(travel);
        this.fel = new ArrayList<>();
        this.bl = 0;
        this.bs = 0;
        this.simulationTable = new ArrayList<>();
        this.timeTable = new ArrayList<>();
        this.rand = new Random();
    }

    private int getTime(int digit, int[] ranges, int[] times) {
        for (int i = 0; i < ranges.length; i++) {
            if (digit >= ranges[i] && digit < (i + 1 < ranges.length ? ranges[i + 1] : 10)) {
                return times[i];
            }
        }
        return times[times.length - 1];
    }

    private int getTruckTime(int truckId, int type) { // type: 2=loadTime, 4=weighTime, 6=travelTime
        for (int[] row : timeTable) {
            if (row[0] == truckId) {
                return row[type];
            }
        }
        return 0;
    }

    public String runSimulation() {
        for (int i = 1; i <= numTrucks; i++) {
            int loadDigit = rand.nextInt(10);
            int loadTime = getTime(loadDigit, new int[]{1, 4, 9}, new int[]{5, 10, 15});
            int weighDigit = rand.nextInt(10);
            int weighTime = getTime(weighDigit, new int[]{1, 4, 8}, new int[]{12, 14, 16});
            int travelDigit = rand.nextInt(10);
            int travelTime = getTime(travelDigit, new int[]{1, 5, 8}, new int[]{40, 60, 80});
            timeTable.add(new int[]{i, loadDigit, loadTime, weighDigit, weighTime, travelDigit, travelTime});
        }
        for (int truck : loader) {
            int loadTime = getTruckTime(truck, 2);
            fel.add(new int[]{1, loadTime, truck}); // EL event
        }
        for (int truck : scale) {
            int weighTime = getTruckTime(truck, 4);
            fel.add(new int[]{2, weighTime, truck}); // EW event
        }
        fel.sort((a, b) -> a[1] == b[1] ? a[0] - b[0] : a[1] - b[1]);


        addTableRow(0);

        int currentTime = 0;
        int prevTime = 0;

        while (!fel.isEmpty() && currentTime < stopTime) {
            int[] event = fel.remove(0);
            currentTime = event[1];
            if (currentTime > stopTime) {
                currentTime = stopTime;
                updateBusyTimes(prevTime, currentTime);
                addTableRow(currentTime);
                break;
            }
            int truckId = event[2];
            updateBusyTimes(prevTime, currentTime);

            if (event[0] == 1) { // EL
                loader.remove((Integer) truckId);
                initialState[1]--;
                scaleQueue.add(truckId);
                initialState[2]++;
                if (!loaderQueue.isEmpty() && initialState[1] < numLoaders) {
                    int nextTruck = loaderQueue.remove(0);
                    initialState[0]--;
                    loader.add(nextTruck);
                    initialState[1]++;
                    int loadTime = getTruckTime(nextTruck, 2);
                    fel.add(new int[]{1, currentTime + loadTime, nextTruck});
                }
            } else if (event[0] == 2) { // EW
                scale.remove((Integer) truckId);
                initialState[3]--;
                travel.add(truckId);
                int travelTime = getTruckTime(truckId, 6);
                fel.add(new int[]{0, currentTime + travelTime, truckId});
                if (!scaleQueue.isEmpty() && initialState[3] < numScales) {
                    int nextTruck = scaleQueue.remove(0);
                    initialState[2]--;
                    scale.add(nextTruck);
                    initialState[3]++;
                    int weighTime = getTruckTime(nextTruck, 4);
                    fel.add(new int[]{2, currentTime + weighTime, nextTruck});
                }
            } else { // ALQ
                travel.remove((Integer) truckId);
                loaderQueue.add(truckId);
                initialState[0]++;
                if (initialState[1] < numLoaders) {
                    loaderQueue.remove((Integer) truckId);
                    initialState[0]--;
                    loader.add(truckId);
                    initialState[1]++;
                    int loadTime = getTruckTime(truckId, 2);
                    fel.add(new int[]{1, currentTime + loadTime, truckId});
                }
            }
            fel.sort((a, b) -> a[1] == b[1] ? a[0] - b[0] : a[1] - b[1]);
            addTableRow(currentTime);
            prevTime = currentTime;
        }

        // Create JSON output
        JSONObject output = new JSONObject();
        JSONArray timeTableJson = new JSONArray();
        for (int[] row : timeTable) {
            JSONObject rowJson = new JSONObject();
            rowJson.put("truck", "T" + row[0]);
            rowJson.put("loadDigit", row[1]);
            rowJson.put("loadTime", row[2]);
            rowJson.put("weighDigit", row[3]);
            rowJson.put("weighTime", row[4]);
            rowJson.put("travelDigit", row[5]);
            rowJson.put("travelTime", row[6]);
            timeTableJson.put(rowJson);
        }
        output.put("timeTable", timeTableJson);
        output.put("simulationTable", new JSONArray(simulationTable));
        JSONObject utilization = new JSONObject();
        utilization.put("totalTime", stopTime);
        utilization.put("loaderBusyTime", bl);
        utilization.put("scaleBusyTime", bs);
        utilization.put("loaderUtilization", (double) bl / (numLoaders * stopTime) * 100);
        utilization.put("scaleUtilization", (double) bs / stopTime * 100);
        output.put("utilization", utilization);
        return output.toString();
    }

    private void updateBusyTimes(int prevTime, int currentTime) {
        bl += initialState[1] * (currentTime - prevTime);
        bs += initialState[3] * (currentTime - prevTime);
    }

    private String formatFEL() {
        if (fel.isEmpty()) return "None";
        List<String> events = new ArrayList<>();
        for (int[] event : fel) {
            String type = event[0] == 0 ? "ALQ" : event[0] == 1 ? "EL" : "EW";
            events.add(String.format("%s,%d,T%d", type, event[1], event[2]));
        }
        return String.join(",", events);
    }

    private void addTableRow(int time) {
        JSONObject row = new JSONObject();
        row.put("ct", time);
        row.put("state", String.format("(%d,%d,%d,%d)", initialState[0], initialState[1], initialState[2], initialState[3]));
        row.put("loaderQueue", loaderQueue.isEmpty() ? "None" : loaderQueue.toString().replaceAll("[\\[\\]]", ""));
        row.put("scaleQueue", scaleQueue.isEmpty() ? "None" : scaleQueue.toString().replaceAll("[\\[\\]]", ""));
        row.put("loader", loader.isEmpty() ? "None" : loader.toString().replaceAll("[\\[\\]]", ""));
        row.put("scale", scale.isEmpty() ? "None" : scale.toString().replaceAll("[\\[\\]]", ""));
        row.put("travel", travel.isEmpty() ? "None" : travel.toString().replaceAll("[\\[\\]]", ""));
        row.put("fel", formatFEL());
        row.put("bl", bl);
        row.put("bs", bs);
        simulationTable.add(row);
    }
}