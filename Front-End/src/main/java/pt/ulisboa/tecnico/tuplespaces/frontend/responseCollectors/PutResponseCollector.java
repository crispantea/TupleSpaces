package pt.ulisboa.tecnico.tuplespaces.frontend.responseCollectors;

public class PutResponseCollector {

    Integer numberOfResponses;

    public PutResponseCollector() {
        numberOfResponses = 0;
    }

    synchronized public void addResponse() {
        numberOfResponses += 1;
        notify();
    }

    synchronized public void waitUntilAllReceived(int n) throws InterruptedException {
        while (numberOfResponses < n) 
            wait();
    }
}