package dev.tonyd365.stagedesk.desk;

/** The SD-X: the larger desk, eight blocks wide, same software as the SD-1. */
public class SdxBlock extends DeskBlock {

    public SdxBlock(Properties p) {
        super(p);
    }

    @Override
    public int cols() {
        return SdxLayout.COLS + 2;
    }

    @Override
    public int rows() {
        return SdxLayout.ROWS;
    }
}
