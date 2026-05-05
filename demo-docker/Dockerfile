FROM busybox:1.36

LABEL org.opencontainers.image.title="JFrog Docker Demo"
LABEL org.opencontainers.image.description="Small demo image for pushing to the local JFrog Container Registry."

COPY hello.txt /hello.txt

CMD ["sh", "-c", "cat /hello.txt"]
