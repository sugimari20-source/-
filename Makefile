SRC_DIR = src
OUT_DIR = out
MAIN    = SpaceInvaders
SOURCES = $(wildcard $(SRC_DIR)/*.java)

.PHONY: all run clean

all: $(OUT_DIR)
	javac -d $(OUT_DIR) $(SOURCES)

$(OUT_DIR):
	mkdir -p $(OUT_DIR)

run: all
	java -cp $(OUT_DIR) $(MAIN)

clean:
	rm -rf $(OUT_DIR)
