package com.air_awareness_minimap;

import java.util.HashMap;

import com.esri.arcgisruntime.geometry.Envelope;
import com.esri.arcgisruntime.geometry.GeometryEngine;
import com.esri.arcgisruntime.geometry.Point;
import com.esri.arcgisruntime.mapping.Viewpoint;
import com.esri.arcgisruntime.mapping.view.Graphic;
import com.esri.arcgisruntime.mapping.view.SceneView;

import com.??.MainController;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class MiniMapController {
    SceneView sceneView = MainController.sceneView;
    StackPane miniMap = MainController.getInstance().miniMap;
    Node compass = MainController.getInstance().compass;
    Node compassPointer = MainController.getInstance().compassPointer;
    Node compassN = MainController.getInstance().compassN;

    HashMap<String, Boolean> graphicStatus = new HashMap<String, Boolean>();
    HashMap<String, VBox> allGraphics = new HashMap<String, VBox>();

    public void roatateMiniMap(){
        double heading = sceneView.getCurrentViewpointCamera().getHeading(); //connected to camera rotation
        compass.setRotate(heading * (-1));
        miniMap.setRotate(heading * (-1));
        compassN.setRotate(heading);
    }

    public void miniMapCheck(Graphic graphic, String source){
        Boolean flag = false;
        
        // ICAO is a unique aircraft identifier, this can be swapped out for anything on your arcgis graphics
        String icao = (String) graphic.getAttributes().get("ICAO");
        
        // custom graphic visibility solution removed

        Point viewpoint = (Point) graphic.getGeometry();
        double grLat = viewpoint.getX();
        double grLon = viewpoint.getY();

        //get map center
        Envelope extent = (Envelope) sceneView.getCurrentViewpoint(Viewpoint.Type.BOUNDING_GEOMETRY).getTargetGeometry();
        //get map vars
        double mapLon = extent.getCenter().getY();
        double mapLat = extent.getCenter().getX();
        double mapWidthKm = Math.acos(Math.sin(extent.getXMax())*Math.sin(extent.getXMin())+Math.cos(extent.getXMax())*Math.cos(extent.getXMin())*Math.cos(extent.getYMin()-extent.getYMax()))*6371; //6371 is radius of the earth

        //set threshold, like 5(km) or somhow relative to zoom level
        int threshold = (int) mapWidthKm / 5;//(km), this value can be used to shrink/extend the awareness radius

        mapLon = Math.toRadians(mapLon);
        mapLat = Math.toRadians(mapLat);
        //convert others to radians also
        grLat = Math.toRadians(grLat);
        grLon = Math.toRadians(grLon);

        //distance between 2 points
        double distance = Math.acos(Math.sin(mapLat)*Math.sin(grLat)+Math.cos(mapLat)*Math.cos(grLat)*Math.cos(grLon-mapLon))*6371; //6371 is radius of the earth in km


        if(distance < threshold){
            //initial bearing from map center
            double y = Math.sin(grLat-mapLat) * Math.cos(grLon);
            double x = Math.cos(mapLon)*Math.sin(grLon) -
                    Math.sin(mapLon)*Math.cos(grLon)*Math.cos(grLat-mapLat);
            double θ = Math.atan2(y, x);
            double bearing = (θ*180/Math.PI + 360) % 360; // in degrees

        
            //set distance to the amount of pixels of padding
            double pxDistance = ((miniMap.getMinHeight() /100) * ((distance/threshold) * 100));

            miniMapDraw(graphic, pxDistance, bearing, source);
            graphicStatus.put(icao, true); //if within threshold, set active to be drawn
        } else {
            graphicStatus.put(icao, false);
            if(flag){ //if previously true, delete graphic now
                miniMapRemove(icao);
            }
        }
    }

    private void miniMapDraw(Graphic graphic, double distance, double bearing, String source){ //int percentX, int percentY, int quadrant
        //check to see if dot already exists and needs to be moved
        String icao = (String) graphic.getAttributes().get("ICAO");
        VBox rod = allGraphics.get(icao);
        if(rod == null){
            //create circle
            HBox dot = new HBox();
            //create rod to implement length and bearing of the "vector"
            rod = new VBox();
            rod.getChildren().add(dot);
            dot.getStyleClass().add("mmDot");

            // custom source based color implementation removed
            // switch (source){
            //     case "...":
            //         dot.setStyle("-fx-background-color: yellow;");
            //         break;
            //     case "...":
            //         dot.setStyle("-fx-background-color: blue;");
            //         break;
            //     default:
            //         dot.setStyle("-fx-background-color: red;");
            // }

            dot.setStyle("-fx-background-color: red;");

            allGraphics.put(icao, rod);

            //add to stackpane
            miniMap.getChildren().add(rod);
        }
        //otherwise, change the already existing vars
        //use rod as the length of the ray traced to the graphic, aka percentage of minimap height from center
        distance = (distance*2)-1; //double the height rotation is around the center, and minus 1 px because thats the radius of the dot
        rod.setMaxHeight(distance); // should be less than the height of the miniMap
        rod.setMaxWidth(0);
        rod.setRotate(bearing);
        //set rod to center
        StackPane.setAlignment(rod, Pos.CENTER);
    }

    public void miniMapRemove(String icao){
        if(allGraphics.get(icao) == null) return;
        //query mini-icao from page
        VBox graphic = allGraphics.get(icao);
        //remove from stackpane
        Platform.runLater(() -> miniMap.getChildren().remove(graphic));
        //remove from current
        allGraphics.remove(icao);
        //remove status as well
        graphicStatus.remove(icao);
    }
}
