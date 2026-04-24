package com.smartcampus.data;

import com.smartcampus.models.Room;
import com.smartcampus.models.Sensor;
import com.smartcampus.models.SensorReading;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DataStore {
    private static DataStore instance;

    private final Map<String, Room> rooms = new HashMap<>();
    private final Map<String, Sensor> sensors = new HashMap<>();
    private final Map<String, List<SensorReading>> readings = new HashMap<>();

    private DataStore() {
    }

    public static synchronized DataStore getInstance() {
        if (instance == null) {
            instance = new DataStore();
        }
        return instance;
    }

    public Map<String, Room> getRooms() { return rooms; }
    public void addRoom(Room room) { rooms.put(room.getId(), room); }
    public Room getRoom(String id) { return rooms.get(id); }
    public void deleteRoom(String id) { rooms.remove(id); }

    public Map<String, Sensor> getSensors() { return sensors; }
    public void addSensor(Sensor sensor) { 
        sensors.put(sensor.getId(), sensor); 
        Room room = rooms.get(sensor.getRoomId());
        if (room != null) {
            room.getSensorIds().add(sensor.getId());
        }
    }
    public Sensor getSensor(String id) { return sensors.get(id); }

    public List<SensorReading> getReadings(String sensorId) {
        List<SensorReading> sensorReadings = readings.get(sensorId);
        if (sensorReadings == null) {
            return new ArrayList<>();
        }
        return sensorReadings;
    }

    public void addReading(String sensorId, SensorReading reading) {
        List<SensorReading> sensorReadings = readings.get(sensorId);
        if (sensorReadings == null) {
            sensorReadings = new ArrayList<>();
            readings.put(sensorId, sensorReadings);
        }
        sensorReadings.add(reading);

        Sensor sensor = sensors.get(sensorId);
        if (sensor != null) {
            sensor.setCurrentValue(reading.getValue());
        }
    }
}