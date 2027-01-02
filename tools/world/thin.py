"""Blender로 삼각형 수를 줄인다: blender -b -P thin.py -- 입력.npz 출력.npz"""
import bpy,sys,numpy as np
i,o=sys.argv[-2:]; d=np.load(i); out={}
for n in sorted({k[:-2] for k in d.files if k.endswith('_v')}):
    V,T,want=d[n+'_v'],d[n+'_t'],int(d[n+'_n'])
    m=bpy.data.meshes.new(n); m.from_pydata(V.tolist(),[],T.tolist()); m.update(); ob=bpy.data.objects.new(n,m); bpy.context.collection.objects.link(ob)
    if n+'_w' in d.files:
        g=ob.vertex_groups.new(name='keep'); w=d[n+'_w']
        for k in np.unique(np.round(w,1)): g.add(np.where(np.round(w,1)==k)[0].tolist(),float(k),'REPLACE')
    # 먼저 고르게 줄이고, 그다음에 얼굴을 아낀다. 한 번에 하면 촘촘한 얼굴이 몫을 다 차지해 몸통이 무너진다.
    r=min(1,want/len(T)); pre=min(1,r*2.4)
    if pre<1: y=ob.modifiers.new('e','DECIMATE'); y.ratio=pre; y.use_collapse_triangulate=True
    x=ob.modifiers.new('d','DECIMATE'); x.ratio=r/pre; x.use_collapse_triangulate=True
    if n+'_w' in d.files: x.vertex_group='keep'; x.invert_vertex_group=True; x.vertex_group_factor=3.
    e=ob.evaluated_get(bpy.context.evaluated_depsgraph_get()).to_mesh(); 
    v=np.empty(len(e.vertices)*3); e.vertices.foreach_get('co',v); e.calc_loop_triangles(); t=np.empty(len(e.loop_triangles)*3,int); e.loop_triangles.foreach_get('vertices',t)
    out[n+'_v']=v.reshape(-1,3); out[n+'_t']=t.reshape(-1,3); print('얇게',n,len(T),'->',len(t)//3)
np.savez(o,**out)
