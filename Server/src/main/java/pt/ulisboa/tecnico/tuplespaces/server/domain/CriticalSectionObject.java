package pt.ulisboa.tecnico.tuplespaces.server.domain;

public class CriticalSectionObject {
    private int clientId;
    private String searchPattern;

    public CriticalSectionObject(int clientId, String searchPattern) {
        this.clientId = clientId;
        this.searchPattern = searchPattern;
    }

    public int getClientId() { return this.clientId; }
    public String getSearchPattern() { return this.searchPattern; }
}
