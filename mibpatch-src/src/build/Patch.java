import java.io.*; import java.nio.file.*; import java.util.*;
import org.objectweb.asm.*; import org.objectweb.asm.tree.*;
/** Patch <notifier|map|drive|standby> <in classes dir> <out dir> : edits original bytecode; fails if a site is missing. */
public class Patch implements Opcodes {
    static final String T="de/vw/mib/asl/internal/navigation/map/mainmap/touchgestures/", F="de/vw/mib/asl/internal/car/fpa/", S="de/vw/mib/asl/internal/system/";
    static final String HSM="L"+T+"MapViewerTouchgesturesTargetHSM;", FT="L"+F+"HsmTargetFPA;";
    static File in,out;
    static ClassNode read(String n) throws Exception { ClassNode c=new ClassNode(); new ClassReader(Files.readAllBytes(new File(in,n+".class").toPath())).accept(c,0); return c; }
    static void write(ClassNode c) throws Exception { ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS); c.accept(w); File f=new File(out,c.name+".class"); f.getParentFile().mkdirs(); Files.write(f.toPath(),w.toByteArray()); System.out.println("patched "+c.name); }
    static MethodNode m(ClassNode c,String n){ MethodNode r=null; for(MethodNode m:c.methods) if(m.name.equals(n)){ if(r!=null) throw new IllegalStateException("ambiguous "+n); r=m; } if(r==null) throw new IllegalStateException("missing "+n); return r; }
    static void swap(MethodNode m,String owner,String name,String helper,String hname,String desc,int want){ int k=0;
        for(AbstractInsnNode i:m.instructions.toArray()) if(i instanceof MethodInsnNode){ MethodInsnNode x=(MethodInsnNode)i; if(x.owner.equals(owner)&&x.name.equals(name)){ m.instructions.set(x,new MethodInsnNode(INVOKESTATIC,helper,hname,desc,false)); k++; } }
        if(k!=want) throw new IllegalStateException(m.name+": "+name+" x"+k+", want "+want); }
    static InsnList field(String owner,String f,String d){ InsnList l=new InsnList(); l.add(new VarInsnNode(ALOAD,0)); l.add(new FieldInsnNode(GETFIELD,owner,f,d)); return l; }
    public static void main(String[] a) throws Exception { in=new File(a[1]); out=new File(a[2]);
        if(a[0].equals("notifier")){ ClassNode c=read(T+"MapViewerTouchgesturesNotifierDSI"); FieldNode f=null; for(FieldNode x:c.fields) if(x.name.equals("dsiMapViewerControl")) f=x;
            MethodNode n=new MethodNode(ACC_PUBLIC,"mibpatchSetMode","(I)V",null,null); n.instructions.add(field(c.name,f.name,f.desc)); n.instructions.add(new VarInsnNode(ILOAD,1));
            String o=Type.getType(f.desc).getInternalName(); n.instructions.add(new MethodInsnNode(INVOKEINTERFACE,o,"setMode","(I)V",true)); n.instructions.add(new InsnNode(RETURN)); c.methods.add(n); write(c); }
        else if(a[0].equals("map")){ String H=T+"PinchFollow", DP=T+"MapViewerTouchgesturesDataPool", ND=T+"MapViewerTouchgesturesNotifierDSI", NM=T+"MapViewerTouchgesturesNotifierModel";
            ClassNode z=read(T+"MapViewerTouchgesturesStateTwoFingerZoom"); MethodNode s=m(z,"handleStart"),e=m(z,"handleExit");
            swap(s,DP,"getMapMode",H,"mapMode","(L"+DP+";)I",1); swap(s,ND,"setHotPoint",H,"hotPoint","(L"+ND+";Lorg/dsi/ifc/map/Point;)V",1);
            swap(s,NM,"notifyMapMovedTrue",H,"mapMoved","(L"+NM+";)V",1); swap(e,NM,"notifyMapMovedTrue",H,"mapMoved","(L"+NM+";)V",1);
            InsnList l=field(z.name,"target",HSM); l.add(new MethodInsnNode(INVOKESTATIC,H,"begin","("+HSM+")V",false)); s.instructions.insert(l); write(z);
            ClassNode d=read(T+"MapViewerTouchgesturesStateOneFingerDrag"); l=field(d.name,"target",HSM); l.add(new MethodInsnNode(INVOKESTATIC,H,"dragStarted","("+HSM+")V",false)); m(d,"handleStart").instructions.insert(l); write(d); }
        else if(a[0].equals("standby")){ String LOG="L"+S+"util/SystemLogger;"; ClassNode c=read(S+"AslTargetSystemPowerManagementHandling");
            InsnList l=new InsnList(); l.add(new VarInsnNode(ALOAD,1)); l.add(new VarInsnNode(ILOAD,2)); l.add(field(c.name,"systemLogger",LOG));
            l.add(new MethodInsnNode(INVOKESTATIC,S+"LongStandby","clampSignal","(Lorg/dsi/ifc/powermanagement/ClampSignal;I"+LOG+")V",false)); m(c,"dsiPowerManagementUpdateClampSignal").instructions.insert(l); write(c); }
        else if(a[0].equals("drive")){ String H=F+"ReselectDriveMode"; ClassNode c=read(F+"StateWork"); String EV="Lde/vw/mib/genericevents/EventGeneric;";
            InsnList l=field(c.name,"myTarget",FT); l.add(new VarInsnNode(ALOAD,1)); l.add(new MethodInsnNode(INVOKESTATIC,H,"event","("+FT+EV+")Z",false)); LabelNode go=new LabelNode(); l.add(new JumpInsnNode(IFEQ,go)); l.add(new InsnNode(ACONST_NULL)); l.add(new InsnNode(ARETURN)); l.add(go); m(c,"handle").instructions.insert(l);
            l=field(c.name,"myTarget",FT); l.add(new VarInsnNode(ALOAD,1)); l.add(new MethodInsnNode(INVOKESTATIC,H,"clamp","("+FT+"Lorg/dsi/ifc/powermanagement/ClampSignal;)V",false)); m(c,"dsiPowerManagementUpdateClampSignal").instructions.insert(l);
            l=field(c.name,"myTarget",FT); l.add(new VarInsnNode(ILOAD,1)); l.add(new MethodInsnNode(INVOKESTATIC,H,"profile","("+FT+"I)V",false)); m(c,"dsiCarDrivingCharacteristicsUpdateCharismaActiveProfile").instructions.insert(l); write(c); }
        else throw new IllegalArgumentException("unknown patch "+a[0]);
    } }
