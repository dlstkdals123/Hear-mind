package com.hearmind.grpc;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 * <pre>
 * 감정 분석 서비스
 * </pre>
 */
@javax.annotation.Generated(
    value = "by gRPC proto compiler (version 1.60.0)",
    comments = "Source: analysis.proto")
@io.grpc.stub.annotations.GrpcGenerated
public final class AnalysisServiceGrpc {

  private AnalysisServiceGrpc() {}

  public static final java.lang.String SERVICE_NAME = "hearmind.AnalysisService";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<com.hearmind.grpc.AnalysisRequest,
      com.hearmind.grpc.AnalysisResponse> getAnalyzeAudioMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "AnalyzeAudio",
      requestType = com.hearmind.grpc.AnalysisRequest.class,
      responseType = com.hearmind.grpc.AnalysisResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<com.hearmind.grpc.AnalysisRequest,
      com.hearmind.grpc.AnalysisResponse> getAnalyzeAudioMethod() {
    io.grpc.MethodDescriptor<com.hearmind.grpc.AnalysisRequest, com.hearmind.grpc.AnalysisResponse> getAnalyzeAudioMethod;
    if ((getAnalyzeAudioMethod = AnalysisServiceGrpc.getAnalyzeAudioMethod) == null) {
      synchronized (AnalysisServiceGrpc.class) {
        if ((getAnalyzeAudioMethod = AnalysisServiceGrpc.getAnalyzeAudioMethod) == null) {
          AnalysisServiceGrpc.getAnalyzeAudioMethod = getAnalyzeAudioMethod =
              io.grpc.MethodDescriptor.<com.hearmind.grpc.AnalysisRequest, com.hearmind.grpc.AnalysisResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "AnalyzeAudio"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.hearmind.grpc.AnalysisRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.hearmind.grpc.AnalysisResponse.getDefaultInstance()))
              .setSchemaDescriptor(new AnalysisServiceMethodDescriptorSupplier("AnalyzeAudio"))
              .build();
        }
      }
    }
    return getAnalyzeAudioMethod;
  }

  private static volatile io.grpc.MethodDescriptor<com.hearmind.grpc.AudioChunk,
      com.hearmind.grpc.AnalysisResponse> getAnalyzeAudioStreamMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "AnalyzeAudioStream",
      requestType = com.hearmind.grpc.AudioChunk.class,
      responseType = com.hearmind.grpc.AnalysisResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.CLIENT_STREAMING)
  public static io.grpc.MethodDescriptor<com.hearmind.grpc.AudioChunk,
      com.hearmind.grpc.AnalysisResponse> getAnalyzeAudioStreamMethod() {
    io.grpc.MethodDescriptor<com.hearmind.grpc.AudioChunk, com.hearmind.grpc.AnalysisResponse> getAnalyzeAudioStreamMethod;
    if ((getAnalyzeAudioStreamMethod = AnalysisServiceGrpc.getAnalyzeAudioStreamMethod) == null) {
      synchronized (AnalysisServiceGrpc.class) {
        if ((getAnalyzeAudioStreamMethod = AnalysisServiceGrpc.getAnalyzeAudioStreamMethod) == null) {
          AnalysisServiceGrpc.getAnalyzeAudioStreamMethod = getAnalyzeAudioStreamMethod =
              io.grpc.MethodDescriptor.<com.hearmind.grpc.AudioChunk, com.hearmind.grpc.AnalysisResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.CLIENT_STREAMING)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "AnalyzeAudioStream"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.hearmind.grpc.AudioChunk.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  com.hearmind.grpc.AnalysisResponse.getDefaultInstance()))
              .setSchemaDescriptor(new AnalysisServiceMethodDescriptorSupplier("AnalyzeAudioStream"))
              .build();
        }
      }
    }
    return getAnalyzeAudioStreamMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static AnalysisServiceStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<AnalysisServiceStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<AnalysisServiceStub>() {
        @java.lang.Override
        public AnalysisServiceStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new AnalysisServiceStub(channel, callOptions);
        }
      };
    return AnalysisServiceStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static AnalysisServiceBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<AnalysisServiceBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<AnalysisServiceBlockingStub>() {
        @java.lang.Override
        public AnalysisServiceBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new AnalysisServiceBlockingStub(channel, callOptions);
        }
      };
    return AnalysisServiceBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static AnalysisServiceFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<AnalysisServiceFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<AnalysisServiceFutureStub>() {
        @java.lang.Override
        public AnalysisServiceFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new AnalysisServiceFutureStub(channel, callOptions);
        }
      };
    return AnalysisServiceFutureStub.newStub(factory, channel);
  }

  /**
   * <pre>
   * 감정 분석 서비스
   * </pre>
   */
  public interface AsyncService {

    /**
     * <pre>
     * 오디오 분석 요청
     * </pre>
     */
    default void analyzeAudio(com.hearmind.grpc.AnalysisRequest request,
        io.grpc.stub.StreamObserver<com.hearmind.grpc.AnalysisResponse> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getAnalyzeAudioMethod(), responseObserver);
    }

    /**
     * <pre>
     * 스트리밍 분석 (대용량 파일용)
     * </pre>
     */
    default io.grpc.stub.StreamObserver<com.hearmind.grpc.AudioChunk> analyzeAudioStream(
        io.grpc.stub.StreamObserver<com.hearmind.grpc.AnalysisResponse> responseObserver) {
      return io.grpc.stub.ServerCalls.asyncUnimplementedStreamingCall(getAnalyzeAudioStreamMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service AnalysisService.
   * <pre>
   * 감정 분석 서비스
   * </pre>
   */
  public static abstract class AnalysisServiceImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return AnalysisServiceGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service AnalysisService.
   * <pre>
   * 감정 분석 서비스
   * </pre>
   */
  public static final class AnalysisServiceStub
      extends io.grpc.stub.AbstractAsyncStub<AnalysisServiceStub> {
    private AnalysisServiceStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected AnalysisServiceStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new AnalysisServiceStub(channel, callOptions);
    }

    /**
     * <pre>
     * 오디오 분석 요청
     * </pre>
     */
    public void analyzeAudio(com.hearmind.grpc.AnalysisRequest request,
        io.grpc.stub.StreamObserver<com.hearmind.grpc.AnalysisResponse> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getAnalyzeAudioMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     * <pre>
     * 스트리밍 분석 (대용량 파일용)
     * </pre>
     */
    public io.grpc.stub.StreamObserver<com.hearmind.grpc.AudioChunk> analyzeAudioStream(
        io.grpc.stub.StreamObserver<com.hearmind.grpc.AnalysisResponse> responseObserver) {
      return io.grpc.stub.ClientCalls.asyncClientStreamingCall(
          getChannel().newCall(getAnalyzeAudioStreamMethod(), getCallOptions()), responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service AnalysisService.
   * <pre>
   * 감정 분석 서비스
   * </pre>
   */
  public static final class AnalysisServiceBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<AnalysisServiceBlockingStub> {
    private AnalysisServiceBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected AnalysisServiceBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new AnalysisServiceBlockingStub(channel, callOptions);
    }

    /**
     * <pre>
     * 오디오 분석 요청
     * </pre>
     */
    public com.hearmind.grpc.AnalysisResponse analyzeAudio(com.hearmind.grpc.AnalysisRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getAnalyzeAudioMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service AnalysisService.
   * <pre>
   * 감정 분석 서비스
   * </pre>
   */
  public static final class AnalysisServiceFutureStub
      extends io.grpc.stub.AbstractFutureStub<AnalysisServiceFutureStub> {
    private AnalysisServiceFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected AnalysisServiceFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new AnalysisServiceFutureStub(channel, callOptions);
    }

    /**
     * <pre>
     * 오디오 분석 요청
     * </pre>
     */
    public com.google.common.util.concurrent.ListenableFuture<com.hearmind.grpc.AnalysisResponse> analyzeAudio(
        com.hearmind.grpc.AnalysisRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getAnalyzeAudioMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_ANALYZE_AUDIO = 0;
  private static final int METHODID_ANALYZE_AUDIO_STREAM = 1;

  private static final class MethodHandlers<Req, Resp> implements
      io.grpc.stub.ServerCalls.UnaryMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ServerStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ClientStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.BidiStreamingMethod<Req, Resp> {
    private final AsyncService serviceImpl;
    private final int methodId;

    MethodHandlers(AsyncService serviceImpl, int methodId) {
      this.serviceImpl = serviceImpl;
      this.methodId = methodId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public void invoke(Req request, io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_ANALYZE_AUDIO:
          serviceImpl.analyzeAudio((com.hearmind.grpc.AnalysisRequest) request,
              (io.grpc.stub.StreamObserver<com.hearmind.grpc.AnalysisResponse>) responseObserver);
          break;
        default:
          throw new AssertionError();
      }
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public io.grpc.stub.StreamObserver<Req> invoke(
        io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_ANALYZE_AUDIO_STREAM:
          return (io.grpc.stub.StreamObserver<Req>) serviceImpl.analyzeAudioStream(
              (io.grpc.stub.StreamObserver<com.hearmind.grpc.AnalysisResponse>) responseObserver);
        default:
          throw new AssertionError();
      }
    }
  }

  public static final io.grpc.ServerServiceDefinition bindService(AsyncService service) {
    return io.grpc.ServerServiceDefinition.builder(getServiceDescriptor())
        .addMethod(
          getAnalyzeAudioMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              com.hearmind.grpc.AnalysisRequest,
              com.hearmind.grpc.AnalysisResponse>(
                service, METHODID_ANALYZE_AUDIO)))
        .addMethod(
          getAnalyzeAudioStreamMethod(),
          io.grpc.stub.ServerCalls.asyncClientStreamingCall(
            new MethodHandlers<
              com.hearmind.grpc.AudioChunk,
              com.hearmind.grpc.AnalysisResponse>(
                service, METHODID_ANALYZE_AUDIO_STREAM)))
        .build();
  }

  private static abstract class AnalysisServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    AnalysisServiceBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return com.hearmind.grpc.AnalysisProto.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("AnalysisService");
    }
  }

  private static final class AnalysisServiceFileDescriptorSupplier
      extends AnalysisServiceBaseDescriptorSupplier {
    AnalysisServiceFileDescriptorSupplier() {}
  }

  private static final class AnalysisServiceMethodDescriptorSupplier
      extends AnalysisServiceBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    AnalysisServiceMethodDescriptorSupplier(java.lang.String methodName) {
      this.methodName = methodName;
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.MethodDescriptor getMethodDescriptor() {
      return getServiceDescriptor().findMethodByName(methodName);
    }
  }

  private static volatile io.grpc.ServiceDescriptor serviceDescriptor;

  public static io.grpc.ServiceDescriptor getServiceDescriptor() {
    io.grpc.ServiceDescriptor result = serviceDescriptor;
    if (result == null) {
      synchronized (AnalysisServiceGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new AnalysisServiceFileDescriptorSupplier())
              .addMethod(getAnalyzeAudioMethod())
              .addMethod(getAnalyzeAudioStreamMethod())
              .build();
        }
      }
    }
    return result;
  }
}
