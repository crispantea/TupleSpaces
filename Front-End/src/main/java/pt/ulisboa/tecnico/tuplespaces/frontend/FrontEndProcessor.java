import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass.PutRequest;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass.ReadRequest;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass.TakeRequest;
import pt.ulisboa.tecnico.tuplespaces.centralized.contract.TupleSpacesOuterClass.getTupleSpacesStateRequest;
import pt.ulisboa.tecnico.tuplespaces.client.grpc.ClientService;

public class FrontEndProcessor {
    
    private final ClientService clientService;

    public FrontEndProcessor(ClientService clientService) {
        this.clientService = clientService;
    }


    private void putMediator(String[] split) {
        // get the tuple
        String tuple = split[1];

        PutRequest request = PutRequest.newBuilder().setNewTuple(tuple).build();
        clientService.getBlockingStub().put(request);

        System.out.println("[DEBUG]: PUT command sent from Front-End.");
    }

    private String readMediator(String[] split){
        
        // get the tuple
        String tuple = split[1];

        ReadRequest request = ReadRequest.newBuilder().setSearchPattern(tuple).build();
        String response = clientService.getBlockingStub().read(request).getResult();

        System.out.println("[DEBUG]: READ command sent from Front-End.");
        System.out.println("[READ RESPONSE]: Received from Front-End: " + response);

        return response;
    }


    private String takeMediator(String[] split){
        
        // get the tuple
        String tuple = split[1];

        TakeRequest request = TakeRequest.newBuilder().setSearchPattern(tuple).build();
        String response = clientService.getBlockingStub().take(request).getResult();

        System.out.println("[DEBUG]: TAKE command sent from Front-End.");
        System.out.println("[TAKE RESPONSE]: Received from Front-End: " + response);

        return response;
    }

    private String[] getTupleSpacesStateMediator(){

        getTupleSpacesStateRequest request = getTupleSpacesStateRequest.getDefaultInstance();
        String response[] = clientService.getBlockingStub().getTupleSpacesState(request).getTupleList().toArray(new String[0]);

        System.out.println("[DEBUG]: getTupleSpacesState command sent from Front-End.");
        System.out.println("[getTupleSpacesState RESPONSE]: Received from Front-End:");
        for (String tuple : response) {
            System.out.println("TUPLE: " + tuple);
        }

        return response;
    }


}