import grpc
import sys

# Adding the directory to sys.path to access the generated Python protobuf files.
sys.path.insert(1, '../Contract/target/generated-sources/protobuf/python')

# Import the generated classes from the protobuf file
from TupleSpaces_pb2 import tuple_spaces_pb2_grpc, tuple_spaces_pb2


class ClientService:

    # TODO: Find out what is cliend_id
    def __init__(self, host_port: str, client_id: int):
        # Create a gRPC channel and a stub (blocking version)
        self.channel = grpc.insecure_channel(host_port)
        self.stub = tuple_spaces_pb2_grpc.TupleSpacesStub(self.channel)

    # Getter method to retrieve the stub for making gRPC requests
    def get_stub(self):
        return self.stub

    # Method to properly shut down the gRPC channel when it's no longer needed
    def shutdown(self):
        self.channel.close()