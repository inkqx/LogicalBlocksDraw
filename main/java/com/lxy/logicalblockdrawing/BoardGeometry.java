package com.lxy.logicalblockdrawing;

/**
 * 棋盘绘制尺寸计算。
 *
 * 原来的绘制坐标全部按 1015x815 画布、120px 格子写死，换到其它分辨率就会错位或被裁掉。
 * 这里改为根据控件实际像素尺寸、关卡规模以及提示数字的多少来计算棋盘位置，
 * 所有坐标都是整数像素，配合关闭抗锯齿的直线/矩形可以保证格子边缘清晰不发虚。
 */
final class BoardGeometry {

    /** 每个提示数字占用的宽度（相对格子边长） */
    private static final float HINT_STEP = 0.72f;
    /** 提示区与棋盘之间的间隙（相对格子边长） */
    private static final float HINT_GAP = 0.18f;
    /** 四周最少留白（相对格子边长） */
    private static final float OUTER = 0.12f;
    /** 提示数字字号（相对格子边长） */
    private static final float TEXT = 0.52f;

    final int viewWidth;
    final int viewHeight;
    final int level;
    /** 单个格子的边长（像素，整数保证网格清晰） */
    final int cell;
    final int boardLeft;
    final int boardTop;
    final int boardSize;
    /** 棋盘左侧提示区宽度 */
    final float hintWidth;
    /** 棋盘上方提示区高度 */
    final float hintHeight;
    final float textSize;
    /** 提示数字的行距/列距 */
    final float hintStep;

    private BoardGeometry(int viewWidth, int viewHeight, int level, int cell, int boardLeft,
                          int boardTop, int boardSize, float hintWidth, float hintHeight,
                          float textSize, float hintStep) {
        this.viewWidth = viewWidth;
        this.viewHeight = viewHeight;
        this.level = level;
        this.cell = cell;
        this.boardLeft = boardLeft;
        this.boardTop = boardTop;
        this.boardSize = boardSize;
        this.hintWidth = hintWidth;
        this.hintHeight = hintHeight;
        this.textSize = textSize;
        this.hintStep = hintStep;
    }

    /**
     * @param upHints   上方提示里最多的一列有多少个数字
     * @param leftHints 左侧提示里最多的一行有多少个数字
     */
    static BoardGeometry compute(int viewWidth, int viewHeight, int level, int upHints, int leftHints) {
        if (viewWidth <= 0 || viewHeight <= 0 || level <= 0) {
            return new BoardGeometry(Math.max(viewWidth, 0), Math.max(viewHeight, 0), level,
                    0, 0, 0, 0, 0f, 0f, 0f, 0f);
        }
        upHints = Math.max(0, upHints);
        leftHints = Math.max(0, leftHints);

        // 以“格子”为单位计算整个区域需要多少宽/高，取两个方向都能放下的最大值
        float unitsW = level + leftHints * HINT_STEP + HINT_GAP + OUTER * 2f;
        float unitsH = level + upHints * HINT_STEP + HINT_GAP + OUTER * 2f;
        int cell = (int) Math.floor(Math.min(viewWidth / unitsW, viewHeight / unitsH));
        if (cell < 2) {
            cell = 2;
        }

        int boardSize = cell * level;
        float hintWidth = leftHints * HINT_STEP * cell;
        float hintHeight = upHints * HINT_STEP * cell;
        float totalWidth = hintWidth + HINT_GAP * cell + boardSize;
        float totalHeight = hintHeight + HINT_GAP * cell + boardSize;

        int boardLeft = Math.round((viewWidth - totalWidth) / 2f + hintWidth + HINT_GAP * cell);
        int boardTop = Math.round((viewHeight - totalHeight) / 2f + hintHeight + HINT_GAP * cell);
        // 四舍五入后做一次保护，确保棋盘完整落在控件内
        boardLeft = Math.max(0, Math.min(boardLeft, viewWidth - boardSize));
        boardTop = Math.max(0, Math.min(boardTop, viewHeight - boardSize));

        return new BoardGeometry(viewWidth, viewHeight, level, cell, boardLeft, boardTop, boardSize,
                hintWidth, hintHeight, cell * TEXT, cell * HINT_STEP);
    }

    /** 第 column 列（从 1 开始）左边界 */
    int cellLeft(int column) {
        return boardLeft + cell * (column - 1);
    }

    /** 第 row 行（从 1 开始）上边界 */
    int cellTop(int row) {
        return boardTop + cell * (row - 1);
    }

    int boardRight() {
        return boardLeft + boardSize;
    }

    int boardBottom() {
        return boardTop + boardSize;
    }

    /** 第 index 列（从 0 开始）中心横坐标 */
    float columnCenter(int index) {
        return boardLeft + cell * index + cell / 2f;
    }

    /** 第 index 行（从 0 开始）中心纵坐标 */
    float rowCenter(int index) {
        return boardTop + cell * index + cell / 2f;
    }

    int thinLineWidth() {
        return Math.max(1, Math.round(cell * 0.022f));
    }

    int boldLineWidth() {
        return Math.max(thinLineWidth() + 1, Math.round(cell * 0.045f));
    }

    int borderWidth() {
        return Math.max(thinLineWidth() + 1, Math.round(cell * 0.055f));
    }

    /** 选中框线宽，取偶数保证描边落在整像素上 */
    int selectionWidth() {
        int width = Math.max(2, Math.round(cell * 0.05f));
        return (width & 1) == 0 ? width : width + 1;
    }
}
