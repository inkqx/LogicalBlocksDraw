package com.lxy.logicalblockdrawing;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.support.annotation.Nullable;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;


//自定义控件，入门与简单模式
public class BlockViewEasy extends View {

    private static final int LEVEL = 5;//关卡规格（5*5）

    //统一配色，避免各模式各写一套颜色
    private static final int COLOR_TRUE = 0xFF0099FF;//已确认的蓝格
    private static final int COLOR_FALSE = 0xFFC0C0C0;//已标记的空格
    private static final int COLOR_LINE = 0xFFB0BEC5;//内部细线
    private static final int COLOR_LINE_BOLD = 0xFF78909C;//每5格一条粗线
    private static final int COLOR_BORDER = 0xFF263238;//外边框
    private static final int COLOR_HINT = 0xFF37474F;//提示数字
    private static final int COLOR_SELECTED = 0xFFFF1744;//选中框
    private static final int COLOR_CARD = 0xF2FFFFFF;//棋盘底板
    private static final int COLOR_CARD_SHADOW = 0x33000000;//底板阴影

    private int[] oldXY={1,1};//表示原本显示的xy轴的顺序，默认一开始为1,1
    private int[] newXY={1,1};//表示新的显示xy轴的顺序，默认一开始为1,1
    private ArrayList alTrue=new ArrayList();//用来记录所有判断为√的正确坐标,如1,1
    private ArrayList alFalse=new ArrayList();//用来记录所有判断为x的正确坐标
    //画布缓冲区，尺寸跟随控件大小，绘制时 1:1 输出，避免位图缩放发虚
    private Bitmap bitmap;
    Canvas cachecanvas=new Canvas();//画布缓冲区
    boolean getTips=false;//是否已经将要解析的文件解析完毕，默认还没有
    //读取并解析图片
    ImageRead imageRead=new ImageRead();
    List<List> listsX;
    List<List> listsY;

    Paint paint=new Paint();//棋盘底色画笔
    Paint card=new Paint();//棋盘底板画笔
    Paint shadow=new Paint();//底板阴影画笔
    Paint line=new Paint();//内部线画笔
    Paint border=new Paint();//边框画笔
    Paint choose=new Paint();//选择框画笔
    Paint chooseFill=new Paint();//选择框填充画笔
    Paint chooseTrue=new Paint();//填充格子画笔
    Paint chooseFalse=new Paint();//打错画笔
    Paint tips=new Paint();//数字提示画笔
    Paint showfalse=new Paint();//绘制错误提示
    private int count=0;//统计判断“存在”的格子数
    private boolean result=true;//判断结果
    private int countFalse=0;//错误次数
    private boolean isSave=false;//是否是diy图片，diy则不解析图片

    public BlockViewEasy(Context context) {
        super(context);
    }

    //解析资源图片
    public void set(String name){
        Class drawable = R.drawable.class;
        try {
            Field field = drawable.getField(name+"");
            int res_ID = field.getInt(field.getName());
            listsX = imageRead.getListX(((BitmapDrawable)getResources().getDrawable(res_ID)).getBitmap(),LEVEL);
            listsY = imageRead.getListY(((BitmapDrawable)getResources().getDrawable(res_ID)).getBitmap(),LEVEL);
            getTips=true;
        } catch (Exception e) {
            Log.i("----------------------","解析报错了！");
        }
    }

    //解析自制的图片
    public  void setDiy(String imgPath)
    {
        Bitmap bitmap = null;
        try
        {
            FileInputStream fis = null;
            try {
                Log.i("------------------","easy解析path:"+imgPath);
                fis = new FileInputStream(new File(imgPath));
            } catch (FileNotFoundException e) {
                Log.i("-----------------------","easy解析失败diy");
                e.printStackTrace();
            }
            bitmap= (Bitmap) BitmapFactory.decodeStream(fis);
        } catch (Exception e) { }
        listsX=imageRead.getListX(bitmap,LEVEL);
        listsY=imageRead.getListY(bitmap,LEVEL);
        getTips=true;
    }


    //如果是diy，则不解析图片
    public void isSave()
    {
        isSave=true;
    }

    //当android需要调用自定义view时就会调用view的ondraw方法
    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        int width=getWidth();
        int height=getHeight();
        if(width<=0||height<=0)
        {
            return;
        }
        ensureBuffer(width,height);
        //所有位置都按控件当前尺寸实时计算，不再依赖固定像素
        BoardGeometry geometry=BoardGeometry.compute(width,height,LEVEL,maxHintCount(listsX),maxHintCount(listsY));
        buffer(geometry);
        canvas.drawBitmap(bitmap,0,0,null);
        //如果diy就不绘制图片
        if (!isSave)
        {
            //绘制错误提示（直接画在当前选中的格子上）
            if(result==false)
            {
                showfalse.setAntiAlias(true);
                showfalse.setColor(0xFFD32F2F);
                showfalse.setFakeBoldText(true);
                showfalse.setTextAlign(Paint.Align.CENTER);
                showfalse.setTextSize(Math.max(12f,geometry.cell*0.34f));
                canvas.drawText("判断错误",geometry.columnCenter(newXY[0]-1),
                        geometry.rowCenter(newXY[1]-1)+geometry.cell*0.12f,showfalse);
                result=true;
            }
        }

        //绘制选中框
        drawSelection(canvas,geometry);
    }

    //绘制当前选中的格子
    private void drawSelection(Canvas canvas,BoardGeometry geometry)
    {
        int left=geometry.cellLeft(newXY[0]);
        int top=geometry.cellTop(newXY[1]);
        chooseFill.setColor(0x33FF1744);
        chooseFill.setStyle(Paint.Style.FILL);
        canvas.drawRect(left,top,left+geometry.cell,top+geometry.cell,chooseFill);

        int stroke=geometry.selectionWidth();
        int inset=stroke/2;
        choose.setColor(COLOR_SELECTED);
        choose.setStrokeWidth(stroke);
        choose.setStyle(Paint.Style.STROKE);
        choose.setAntiAlias(false);//整像素描边，保证边缘锐利
        canvas.drawRect(left+inset,top+inset,left+geometry.cell-inset,top+geometry.cell-inset,choose);
    }

    //调用方向键后的新定位
    public int[] setnewXY(String direction)
    {
        switch (direction)
        {
            case "Left":
                if(oldXY[0]!=1)
                {
                    newXY[0]=oldXY[0]-1;
                    oldXY[0]=newXY[0];
                }else{
                    newXY[0]=5;
                    oldXY[0]=newXY[0];
                }
                break;
            case "Up":
                if(oldXY[1]!=1)
                {
                    newXY[1]=oldXY[1]-1;
                    oldXY[1]=newXY[1];
                }
                else{
                    newXY[1]=5;
                    oldXY[1]=newXY[1];
                }
                break;
            case "Right":
                if(oldXY[0]!=5)
                {
                    newXY[0]=oldXY[0]+1;
                    oldXY[0]=newXY[0];
                }
                else{
                    newXY[0]=1;
                    oldXY[0]=newXY[0];
                }
                break;
            case "Down":
                if(oldXY[1]!=5)
                {
                    newXY[1]=oldXY[1]+1;
                    oldXY[1]=newXY[1];
                }
                else {
                    newXY[1]=1;
                    oldXY[1]=newXY[1];
                }
                break;
        }
        return newXY;
    }


    //自制关卡时判断坐标是否重复，重复就删除
    public boolean DIYisReapeat(){
        //默认不重复
        boolean repeat=true;
        Log.i("-------------------","是否重复");
        for(int i=0;i<alTrue.size()/2;i++)
        {
            if(newXY[0]==(int)alTrue.get(2*i)&&newXY[1]==(int)alTrue.get(2*i+1))
            {
                alTrue.remove(2*i);
                //因为删除之后自动超前推进了，所以2*i+1变成2*i
                alTrue.remove(2*i);
                repeat=false;
            }
        }
        return repeat;
    }


    //游玩时判断坐标是否重复
    public boolean isReapeat(){
        //默认不重复
        boolean repeat=true;
        Log.i("-------------------","是否重复");
        for(int i=0;i<alTrue.size()/2;i++)
        {
            if(newXY[0]==(int)alTrue.get(2*i)&&newXY[1]==(int)alTrue.get(2*i+1))
            {
                Log.i("-------------------","Y");
                repeat=false;
            }
        }
        if(repeat)
        {
            Log.i("-------------------","N");
            count++;
        }
        return repeat;
    }

    //判断
    public boolean Result()
    {
        if(imageRead.result(newXY))
        {
            return true;
        }
        else
        {
            //判断错了
            countFalse++;
            Log.i("----------------------","错次数："+countFalse);
            result=false;
            postInvalidate();
            return false;
        }
    }

    //将判断的坐标填入数组
    public void Choose(String string)
    {
        if(string.equals("chooseTrue"))
        {
            alTrue.add(newXY[0]);
            alTrue.add(newXY[1]);
        }
        else {
            alFalse.add(newXY[0]);
            alFalse.add(newXY[1]);
        }
    }

    //判断游戏是否结束
    public boolean isFinished()
    {
        if(imageRead.isFinished(count))
        {
            return true;
        }else return false;
    }

    //传递错误次数
    public int getCountFalse()
    {
        Log.i("----------------------","错2次数："+countFalse);
        return countFalse;

    }

    //传递总的正确数目
    public int getCount()
    {
        return count;
    }

    //保存图片
    @SuppressLint("WrongThread")
    public void Sava()
    {
        int width=getWidth();
        int height=getHeight();
        if(width<=0||height<=0)
        {
            return;
        }
        ensureBuffer(width,height);
        BoardGeometry geometry=BoardGeometry.compute(width,height,LEVEL,maxHintCount(listsX),maxHintCount(listsY));
        if(geometry.boardSize<=0)
        {
            return;
        }
        buffer(geometry);
        //按当前棋盘位置裁剪，不再写死 410,210,600,600
        Bitmap bitmapSave=Bitmap.createBitmap(bitmap,geometry.boardLeft,geometry.boardTop,geometry.boardSize,geometry.boardSize);
        //创建app的文件夹
        File appDir = new File(Environment.getExternalStorageDirectory(), "LogicalBlock");
        if (!appDir.exists()) {
            appDir.mkdir();
        }
        //用系统时间生成文件名，可以确保不会因为重名出错
        String fileName=System.currentTimeMillis()+".jpg";
        //创建文件
        File file = new File(appDir, fileName);
        try {
            //写入文件内容
            FileOutputStream fos = new FileOutputStream(file);
            bitmapSave.compress(Bitmap.CompressFormat.JPEG, 100, fos);
            fos.flush();
            fos.close();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        // 再把文件插入到系统图库
        try {
            MediaStore.Images.Media.insertImage(getContext().getContentResolver(),file.getAbsolutePath() ,fileName,null);
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            Log.i("--------------------","写入失败");
        }
        // 最后通知图库更新
        getContext().sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.parse("file://" + appDir)));
    }


    public BlockViewEasy(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    //缓冲区尺寸与控件一致，尺寸变化时重建
    private void ensureBuffer(int width,int height)
    {
        if(bitmap!=null&&bitmap.getWidth()==width&&bitmap.getHeight()==height)
        {
            return;
        }
        recycleBuffer();
        bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
    }

    private void recycleBuffer()
    {
        cachecanvas.setBitmap(null);
        if(bitmap!=null&&!bitmap.isRecycled())
        {
            bitmap.recycle();
        }
        bitmap=null;
    }

    @Override
    protected void onDetachedFromWindow()
    {
        super.onDetachedFromWindow();
        recycleBuffer();
    }

    //提示数字里最多的个数，用来给提示区预留空间
    private int maxHintCount(List<List> lists)
    {
        int max=0;
        if(lists!=null)
        {
            for(int i=0;i<lists.size();i++)
            {
                List list=lists.get(i);
                if(list!=null&&list.size()>max)
                {
                    max=list.size();
                }
            }
        }
        return max;
    }

    //建立缓冲区，事先把应显示的背景、格子与提示绘制成图片
    public void buffer(BoardGeometry geometry)
    {
        if(bitmap==null||geometry.cell<=0)
        {
            return;
        }
        cachecanvas.setBitmap(bitmap);
        bitmap.eraseColor(Color.TRANSPARENT);

        //棋盘底板：把提示区与棋盘放在同一张浅色卡片上，提升对比度
        float pad=Math.max(2f,geometry.cell*0.10f);
        float radius=Math.max(8f,geometry.cell*0.35f);
        float cardLeft=Math.max(0f,geometry.boardLeft-geometry.hintWidth-pad);
        float cardTop=Math.max(0f,geometry.boardTop-geometry.hintHeight-pad);
        float cardRight=Math.min(geometry.viewWidth,geometry.boardRight()+pad);
        float cardBottom=Math.min(geometry.viewHeight,geometry.boardBottom()+pad);
        shadow.setColor(COLOR_CARD_SHADOW);
        shadow.setAntiAlias(true);
        cachecanvas.drawRoundRect(new RectF(cardLeft+2f,cardTop+3f,cardRight+2f,cardBottom+3f),radius,radius,shadow);
        card.setColor(COLOR_CARD);
        cachecanvas.drawRoundRect(new RectF(cardLeft,cardTop,cardRight,cardBottom),radius,radius,card);

        //背景颜色
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.FILL);
        cachecanvas.drawRect(geometry.boardLeft,geometry.boardTop,geometry.boardRight(),geometry.boardBottom(),paint);
        //绘制判断的结果
        chooseTrue.setColor(COLOR_TRUE);
        chooseTrue.setStyle(Paint.Style.FILL);
        chooseFalse.setColor(COLOR_FALSE);
        chooseFalse.setStyle(Paint.Style.FILL);
        for(int i=0;i<(alFalse.size()/2);i++)
        {
            int column=(Integer) alFalse.get(i*2);
            int row=(Integer) alFalse.get(i*2+1);
            cachecanvas.drawRect(geometry.cellLeft(column),geometry.cellTop(row),
                    geometry.cellLeft(column)+geometry.cell,geometry.cellTop(row)+geometry.cell,chooseFalse);
        }
        for(int i=0;i<(alTrue.size()/2);i++)
        {
            int column=(Integer) alTrue.get(i*2);
            int row=(Integer) alTrue.get(i*2+1);
            cachecanvas.drawRect(geometry.cellLeft(column),geometry.cellTop(row),
                    geometry.cellLeft(column)+geometry.cell,geometry.cellTop(row)+geometry.cell,chooseTrue);
        }
        //绘制内部线：整数像素的填充矩形，避免描边跨半像素导致发虚
        line.setStyle(Paint.Style.FILL);
        line.setAntiAlias(false);
        line.setColor(COLOR_LINE);
        int thin=geometry.thinLineWidth();
        for(int i=1;i<LEVEL;i++)
        {
            if(LEVEL>5&&i%5==0)
            {
                continue;
            }
            int x=geometry.boardLeft+i*geometry.cell;
            cachecanvas.drawRect(x-thin/2,geometry.boardTop,x-thin/2+thin,geometry.boardBottom(),line);
            int y=geometry.boardTop+i*geometry.cell;
            cachecanvas.drawRect(geometry.boardLeft,y-thin/2,geometry.boardRight(),y-thin/2+thin,line);
        }
        //每5格一条粗线
        line.setColor(COLOR_LINE_BOLD);
        int bold=geometry.boldLineWidth();
        for(int i=5;i<LEVEL;i+=5)
        {
            int x=geometry.boardLeft+i*geometry.cell;
            cachecanvas.drawRect(x-bold/2,geometry.boardTop,x-bold/2+bold,geometry.boardBottom(),line);
            int y=geometry.boardTop+i*geometry.cell;
            cachecanvas.drawRect(geometry.boardLeft,y-bold/2,geometry.boardRight(),y-bold/2+bold,line);
        }
        //绘制外部边框
        border.setColor(COLOR_BORDER);
        border.setStyle(Paint.Style.FILL);
        border.setAntiAlias(false);
        int borderWidth=geometry.borderWidth();
        cachecanvas.drawRect(geometry.boardLeft,geometry.boardTop,geometry.boardRight(),geometry.boardTop+borderWidth,border);
        cachecanvas.drawRect(geometry.boardLeft,geometry.boardBottom()-borderWidth,geometry.boardRight(),geometry.boardBottom(),border);
        cachecanvas.drawRect(geometry.boardLeft,geometry.boardTop+borderWidth,geometry.boardLeft+borderWidth,geometry.boardBottom()-borderWidth,border);
        cachecanvas.drawRect(geometry.boardRight()-borderWidth,geometry.boardTop+borderWidth,geometry.boardRight(),geometry.boardBottom()-borderWidth,border);

        //绘制数字提示信息
        tips.setTextSize(geometry.textSize);
        tips.setColor(COLOR_HINT);
        tips.setAntiAlias(true);
        tips.setFakeBoldText(true);
        tips.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
        if(getTips&&listsX!=null&&listsY!=null)
        {
            float hintPad=geometry.cell*0.10f;
            tips.setTextAlign(Paint.Align.CENTER);
            for(int i=0;i<listsX.size()&&i<LEVEL;i++)
            {
                List column=listsX.get(i);
                for (int j=0;j<column.size();j++)
                {
                    cachecanvas.drawText(""+column.get(column.size()-j-1),geometry.columnCenter(i),
                            geometry.boardTop-hintPad-j*geometry.hintStep,tips);
                }
            }
            tips.setTextAlign(Paint.Align.RIGHT);
            for(int i=0;i<listsY.size()&&i<LEVEL;i++)
            {
                List row=listsY.get(i);
                for(int j=0;j<row.size();j++)
                {
                    cachecanvas.drawText(""+row.get(row.size()-j-1),geometry.boardLeft-hintPad-j*geometry.hintStep,
                            geometry.rowCenter(i)+geometry.textSize*0.35f,tips);
                }
            }
        }
    }
}
