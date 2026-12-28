package org.bukkit.event.server;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.map.MapView;

/**
 * Called when a map is initialized.
 */
public class MapInitializeEvent extends ServerEvent {

    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final MapView mapView;
    
    public MapInitializeEvent(MapView mapView) {
        super(Event.Type.MAP_INITIALIZE);
        this.mapView = mapView;
    }
    
    /**
     * Gets the map initialized in this event.
     * 
     * @return Map for this event
     */
    public MapView getMap() {
        return this.mapView;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
