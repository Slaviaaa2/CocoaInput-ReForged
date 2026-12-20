CC	?= x86_64-w64-mingw32-gcc
CFLAGS	= -O2 -Wall
OBJS	= libwincocoainput.o logger.o
LIBS	= -limm32 -luser32
TARGET	= libwincocoainput.dll
DISTDIR	= ../../src/main/resources/win/
RM	= rm
CP	= cp

all: $(TARGET)

install: $(TARGET)
	$(CP) -f $(TARGET) $(DISTDIR)

$(TARGET): $(OBJS)
	$(CC) $(CFLAGS) -shared -o $@ $(OBJS) $(LIBS)

.c.o:
	$(CC) $(CFLAGS) -c $<

clean:
	$(RM) -f $(TARGET) $(OBJS)
