package util;

import graph.WeightedGraph;
import model.Location;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CSVReader {

    public static List<Location> readCandidates(String filePath) {

        List<Location> locations = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {

            String line;

            // Skip header
            br.readLine();

            while ((line = br.readLine()) != null) {

                String[] data = line.split(",");

                String locationId = data[0].trim();
                double priorityScore = Double.parseDouble(data[1].trim());

                locations.add(new Location(locationId, priorityScore));
            }

        } catch (IOException e) {
            System.out.println("Error reading file: " + filePath);
            e.printStackTrace();
        }

        return locations;
    }

    public static WeightedGraph<String> readPaths(String filePath) {

        WeightedGraph<String> graph = new WeightedGraph<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {

            String line;
            br.readLine(); // skip header

            while ((line = br.readLine()) != null) {

                if (line.isBlank()) {
                    continue;
                }

                String[] data = line.split(",");

                String from = data[0].trim();
                String to = data[1].trim();
                double weight = Double.parseDouble(data[2].trim());

                graph.addUndirectedEdge(from, to, weight);
            }

        } catch (IOException e) {
            System.out.println("Error reading file: " + filePath);
            e.printStackTrace();
        }

        return graph;
    }
}