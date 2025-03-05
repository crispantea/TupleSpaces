import grpc
import sys

sys.path.insert(1, '../Contract/target/generated-sources/protobuf/python')

import TupleSpaces_pb2_grpc


class ClientService:

    def __init__(self, host_port: str, client_id: int):
        self.channel = grpc.insecure_channel(host_port)
        self.stub = TupleSpaces_pb2_grpc.TupleSpacesStub(self.channel)

    def get_stub(self):
        return self.stub

    def shutdown(self):
        self.channel.close()