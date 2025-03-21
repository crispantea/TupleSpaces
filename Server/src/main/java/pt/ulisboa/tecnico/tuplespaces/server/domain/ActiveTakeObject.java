package pt.ulisboa.tecnico.tuplespaces.server.domain;

import java.util.ArrayList;
import java.util.List;

public class ActiveTakeObject {
    private String request;
    private List<String> excludeSpaces;

    public ActiveTakeObject(String request, List<String> excludeSpaces) {
        this.request = request;
        this.excludeSpaces = new ArrayList<String>(excludeSpaces);
    }

    public String get_request() { return this.request; }
    public List<String> get_excluded() { return this.excludeSpaces; }

    // Checks if this Regex Space includes the tuple passed as argument
    public boolean includes(String tuple) {
        if (!tuple.matches(this.request)) return false;

        for (String excludedSpace : this.excludeSpaces) {
            if (tuple.matches(excludedSpace)) return false;
        }

        return true;
    }

    // Removes a space from this object's exclude spaces (if any)
    public void remove_exclusion(String tuple) {
        this.excludeSpaces.remove(tuple);
    }
    
}
