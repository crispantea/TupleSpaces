package pt.ulisboa.tecnico.tuplespaces.frontend.grpc;

import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Context;
import io.grpc.Contexts;

public class HeaderFrontEndInterceptor implements ServerInterceptor {
    
    private static final Metadata.Key<String> DELAY_HEADER_KEY =
      Metadata.Key.of("request_delay_key", Metadata.ASCII_STRING_MARSHALLER);
    
    private static final Context.Key<String> HEADER_VALUE_CONTEXT_KEY = Context.key("contextKey");


    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                                    ServerCall<ReqT, RespT> call,
                                    final Metadata requestHeaders,
                                    ServerCallHandler<ReqT, RespT> next) {
        
        String headerValue = requestHeaders.get(DELAY_HEADER_KEY);

        if (headerValue != null) {
            Context context = Context.current().withValue(HEADER_VALUE_CONTEXT_KEY, headerValue);
            return Contexts.interceptCall(context, call, requestHeaders, next);
        }
        
        return next.startCall(call, requestHeaders);
    }

    public static Context.Key<String> getContextKey() {
        return HEADER_VALUE_CONTEXT_KEY;
    }

}
