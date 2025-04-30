(* Compile:
ocamlopt graphics.cmxa unix.cmxa str.cmxa graphoth.ml -o graphoth
 *)

(*
The program returns as exit code (64+white-black)
If an error has occurred, 255 is returned.
It is thus possible to use it in scripts to set up tournaments by just
checking the exit code
 *)

(* 
In referee mode, no graphics are displayed and time controls
are strictly enforced: you are out of time => you lose 64-0 
*)

(* Options:
Usage: graph -fap first_program -sap second_program -wait -time t
  -fap First Program Name (default: no program)
  -sap Second Program Name (default: no program)
  -time Time by game in s (default: 60s)
  -wait Wait before closing graphic window (default: false)
  -referee Sets referee mode (default: false)
  -help  Display this list of options
  --help  Display this list of options
 *)
let size=3;;



let nb_args1=0;;
let nb_args2=0;;

let referee = ref false;;

exception Sortie2 of int;;
let is_full tab x y=
  try
    for i=0 to size-1 do
      for j=0 to size-1 do
        if tab.(x).(y).(i).(j)=0 then raise Exit;
      done;
    done;
    true;
  with Exit -> false;;

let is_won tab x y color =
  try (
    for i=0 to size-1 do
      if (tab.(x).(y).(i).(0)=color)&&(tab.(x).(y).(i).(1)=color)&&(tab.(x).(y).(i).(2)=color) then raise Exit;
    done;
    for i=0 to size-1 do
      if (tab.(x).(y).(0).(i)=color)&&(tab.(x).(y).(1).(i)=color)&&(tab.(x).(y).(2).(i)=color) then raise Exit;
    done;
    if (tab.(x).(y).(0).(0)=color)&&(tab.(x).(y).(1).(1)=color)&&(tab.(x).(y).(2).(2)=color) then raise Exit;
    if (tab.(x).(y).(0).(2)=color)&&(tab.(x).(y).(1).(1)=color)&&(tab.(x).(y).(2).(0)=color) then raise Exit;
    false;
  )
  with Exit -> true;;


let is_finished tab x y =
  (is_full tab x y) || (is_won tab x y 1) || (is_won tab x y (-1));;

let test_win tab turn =
  let color = if turn  then -1 else 1 in
  let gtab = Array.make_matrix size size 0 in
  for i=0 to size-1 do
    for j=0 to size-1 do
      if is_won tab i j color then gtab.(i).(j)<-color;
      if is_won tab i j (-color) then gtab.(i).(j)<-(-color);
    done
  done;
  try (
    for i=0 to size-1 do
      if (gtab.(i).(0)=color)&&(gtab.(i).(1)=color)&&(gtab.(i).(2)=color) then raise Exit;
    done;
    for i=0 to size-1 do
      if (gtab.(0).(i)=color)&&(gtab.(1).(i)=color)&&(gtab.(2).(i)=color) then raise Exit;
    done;
    if (gtab.(0).(0)=color)&&(gtab.(1).(1)=color)&&(gtab.(2).(2)=color) then raise Exit;
    if (gtab.(0).(2)=color)&&(gtab.(1).(1)=color)&&(gtab.(2).(0)=color) then raise Exit;
    false;
  )
  with Exit -> true;;

let is_all_finished tab =
  try
    for i = 0 to size-1 do
      for j=0 to size-1 do
        if not (is_finished tab i j) then raise Exit;
      done;
    done;
    true
  with Exit -> false;;

let check tab x1 y1 x2 y2  gridx gridy color =
  try 
    if (((x1<0)||(x1>=size))|| ((y1<0)||(y1>=size))) then raise Exit;
    if (((x2<0)||(x2>=size))|| ((y2<0)||(y2>=size))) then raise Exit;
    if (gridx<> -1)&&((gridx<>x1)||(gridy<>y1)) then raise Exit;
    if is_finished tab x1 y1 then raise Exit;
    if (tab.(x1).(y1).(x2).(y2)<>0) then raise Exit;
    true
  with Exit-> false;;


let play tab x1 y1 x2 y2  gridx gridy color =
  if check tab x1 y1 x2 y2 gridx gridy color then (
    tab.(x1).(y1).(x2).(y2)<-color;
    if is_finished tab x2 y2 then Some (-1,-1)
    else Some(x2,y2))
  else None;;

let extra_width=20 and extra_height=100;;
let square=60;;
let width=square*size*size and height=square*size*size;;
let full_width=width+extra_width and full_height=height+extra_height;;
  
let init_graph () =
  if (not !referee) then (
    let disp = try Sys.getenv("DISPLAY")
               with Not_found -> failwith "DISPLAY not set" in
    Graphics.open_graph (disp^" "^(string_of_int full_width)^"x"^
                           (string_of_int full_height));
    Graphics.auto_synchronize false);;

let affiche tab tw tb  gridx gridy won =
  if (not !referee) then 
    let light_grey = (Graphics.rgb 192 192 192) in
    let dark_grey = (Graphics.rgb 64 64 64) in
    let mid_grey = (Graphics.rgb 128 128 128) in
    let brown = (Graphics.rgb 166 128 100) in
    Graphics.clear_graph ();
    if won=0 then Graphics.set_color mid_grey
    else if won=1 then Graphics.set_color Graphics.white
    else Graphics.set_color Graphics.black;
    Graphics.fill_rect 0 0 full_width full_height;
    Graphics.set_color brown;
    Graphics.fill_rect 0 0 width height;
    if (gridx<> -1) then (
      Graphics.set_color Graphics.green;
      for x=gridx*3 to gridx*3+2 do
        for y=gridy*3 to gridy*3+2 do
          Graphics.fill_rect (x*square) (y*square) square square;
        done;
      done;
    );
    for i=0 to size-1 do
      for j=0 to size-1 do
        if (is_won tab i j 1) || (is_won tab i j (-1)) then (
          if is_won tab i j 1 then Graphics.set_color light_grey;
          if is_won tab i j (-1) then Graphics.set_color dark_grey;
          for x=i*3 to i*3+2 do
            for y = j*3 to j*3+2 do
              Graphics.fill_rect (x*square) (y*square) square square;
            done;
          done;
        )
      done;
    done;
    Graphics.set_color Graphics.black;
    for i=0 to size*size do
      Graphics.moveto (i*square) 0;
      Graphics.lineto (i*square) height;
      if (i mod 3)=0 then (
        Graphics.moveto (i*square+1) 0;
        Graphics.lineto (i*square+1) height;
      )
    done;
    for i=0 to size*size do
      Graphics.moveto 0 (i*square);
      Graphics.lineto width (i*square);
      if (i mod 3)=0 then (
        Graphics.moveto 0 (i*square+1);
        Graphics.lineto width (i*square+1);
      )
    done;
    for i=0 to size -1 do
      for j=0 to size -1 do
        for k=0 to size-1 do
          for l=0 to size-1 do
            let x = i*size+k and y=j*size+l in
            match tab.(i).(j).(k).(l) with
            | 0 -> ()
            | 1 | -1 ->
               if tab.(i).(j).(k).(l)=1 then Graphics.set_color Graphics.white
               else Graphics.set_color Graphics.black;
               Graphics.fill_circle
                 (x*square+square/2)
                 (y*square+square/2)
                 (square/3);
            | x -> failwith "Shoul never happen"
          done;
        done;
      done;
    done;
    Graphics.set_color Graphics.green;
    Graphics.moveto extra_width (full_height-(extra_height-extra_width)/3);
    Graphics.draw_string
      (Printf.sprintf "White Time:  %6.2f" tw);
    Graphics.moveto extra_width (full_height-2*(extra_height-extra_width)/3);
    Graphics.draw_string
      (Printf.sprintf "Black Time:  %6.2f" tb);
    Graphics.synchronize ();;



exception Sortie of int*int*int*int;;
let get_move tab gridx gridy turn=
  let color = if turn then 1 else -1 in
  let (i1,j1,i2,j2)=
    try 
      while true do
        let ev  = Graphics.wait_next_event
                    [Graphics.Button_down] in
        let x = ev.Graphics.mouse_x and y = ev.Graphics.mouse_y in
        let x1 = x/square and y1=y/square in
        let i1=x1/size and i2=x1 mod size and j1=y1/size and j2=y1 mod size in
        Printf.printf "checking1 x=%d y=%d i1=%d j1=%d i2=%d j2=%d gridx=%d gridy=%d\n" x y i1 j1 i2 j2 gridx gridy;
        flush stdout;
        if check tab i1 j1 i2 j2 gridx gridy color then raise (Sortie(i1,j1,i2,j2));
        Printf.printf("check1 not ok\n");
        flush stdout;
      done;
      failwith "Never"
    with Sortie (i1,j1,i2,j2) -> (i1,j1,i2,j2) in
  Printf.printf "i1=%d j1=%d OK\n" i1 j1;
  flush stdout;
  (i1,j1,i2,j2);;
  

let start_prog name args turn =
  if name="" then (None,None,None)
  else (
    let (fd1_in,fd1_out) = Unix.pipe () 
    and (fd2_in,fd2_out) = Unix.pipe () in
    if turn then
      Printf.printf "Starting first program:%s\n" name
    else
      Printf.printf "Starting second program:%s\n" name;
    flush stdout;
    let pid = Unix.create_process name args fd1_in fd2_out Unix.stderr in
    Unix.close fd1_in;Unix.close fd2_out;
    let (fp1,fp2)= (Unix.in_channel_of_descr fd2_in,
                    Unix.out_channel_of_descr fd1_out) in
    (Some fp1,Some fp2,Some pid));;

  
let kill first_in first_out fpid sec_in sec_out spid =
  (match fpid with
   | None -> ()
   | Some pid ->
      let (Some first_in) = first_in and (Some first_out) = first_out in
      close_in first_in;close_out first_out;
      Printf.fprintf stderr "Killing %d\n" pid;flush stderr;
      (try Unix.kill pid Sys.sigkill with _ -> ());
      Printf.fprintf stderr "Waiting for %d\n" pid;flush stderr;
      ignore (Unix.waitpid [] pid));
  
  (match spid with
   | None -> ()
   | Some pid ->
      let (Some sec_in) = sec_in and (Some sec_out) = sec_out in
      close_in sec_in;close_out sec_out;
      Printf.fprintf stderr "Killing %d\n" pid;flush stderr;
      (try Unix.kill pid Sys.sigkill  with _ -> ());
      Printf.fprintf stderr "Waiting for %d\n" pid;flush stderr;
      ignore(Unix.waitpid [] pid));;
  
exception End of (bool*string);;
exception End2 of (bool*string);;

let make_lt t =
  let set mys s = 
    if s.[0]='-' then failwith "Error in argument list"
    else mys :=s in
  List.map (fun x-> (Arg.String (set x))) (Array.to_list t);;

let _ =
  let turn = ref true and gridx = ref (-1) and gridy = ref (-1) in
  let fpn = ref "" and spn = ref "" and time = ref 1. and wait_close = ref true in
  let args1 = Array.init nb_args1 (fun _ -> ref "") 
  and args2 = Array.init nb_args2 (fun _ -> ref "") in
  
  Arg.parse
    [
      ("-fpn",Arg.Set_string fpn,"First Program Name (default: no program)");
      ("-spn",Arg.Set_string spn,"Second Program Name (default: no program)");
      ("-time",Arg.Set_float time,"Time by game in s (default: 60s)");
      ("-referee",Arg.Set referee,"Referee mode (default: false)");
      ("-fpa",Arg.Tuple (make_lt args1),"First program arguments");
      ("-spa",Arg.Tuple (make_lt args2),"Second program arguments");
      ("-wait",Arg.Set wait_close,"Wait before closing graphic window (default: true)")
    ]
    (fun _ -> ())
    "Usage: graph -fpn first_program -spn second_program -wait -time t";
  if !referee && ((!fpn="")||(!spn="")) then
    failwith "referee mode is only possible with two programs";
  let args1=[|!fpn;"1";(string_of_float !time)|] in
  let args2=[|!spn;"2";(string_of_float !time)|] in
  let (first_in,first_out,fpid) = start_prog !fpn args1 true
  and (sec_in,  sec_out  ,spid) = start_prog !spn args2 false in
  try
    let tableau = Array.init size (fun _-> Array.init size (fun _-> Array.init size (fun _ -> Array.make size 0))) 
    and time_black = ref !time and time_white = ref !time in
    (*
    let f signum = raise (End2(!turn,"No answer")) in
    Sys.set_signal Sys.sigalrm (Sys.Signal_handle f);
    ignore                      
      (Unix.setitimer Unix.ITIMER_REAL
         {Unix.it_value=    (3.*. !time);Unix.it_interval=0.});
     *)
    init_graph();
    
    
    affiche tableau !time_white !time_black !gridx !gridy 0;
    
    while (not (test_win tableau !turn))  && (not (is_all_finished tableau)) do
      let (fp1,fp2) =
        if !turn then (first_in,sec_out) else (sec_in,first_out) in
      let color = if !turn then 1 else -1 in
      let t = Unix.gettimeofday() in
      let (i1,j1,i2,j2) =
        match fp1 with 
        | None ->
           Printf.printf "Getting move in board\n";
           flush stdout;
           get_move tableau !gridx !gridy !turn
        | Some fp1 ->
           Printf.printf "Waiting for program\n";
           flush stdout;
           let st = input_line fp1 in
           let best_move = int_of_string st in
           let x1=best_move/1000 and y1=best_move/100 mod 10
           and x2=(best_move/10) mod 10  and y2=best_move mod 10 in
           (x1,y1,x2,y2) in
      Printf.printf "i1=%d j1=%d i2=%d j2=%d\n" i1 j1 i2 j2;
      flush stdout;
      (
        match (play tableau i1 j1 i2 j2 !gridx !gridy color) with
        | None -> failwith "invalid move"
        | Some (gx,gy) ->
           gridx:=gx;gridy:=gy;
           let t = Unix.gettimeofday() -. t in
           if !turn then time_white := !time_white-. t
           else time_black := !time_black -. t;
           affiche tableau !time_white !time_black !gridx !gridy 0;
           turn := not !turn;
           match fp2 with
           | None -> ()
           | Some fp2 ->
              Printf.printf "Sending Move to program\n";
              flush stdout;
              let move = j2+10*i2+100*j1+1000*i1 in
              (try 
                 Printf.fprintf fp2 "%d\n" move;
                 flush fp2;
               with x ->
                 Printf.fprintf stderr "Exception:%s\n" (Printexc.to_string x);
                 flush stderr;
                 raise x);
              Printf.printf "Move %d sent to program\n" move;
              flush stdout
      )
    done;
    if !referee then (
      if (!time_white<0.) then ()
      else if (!time_black<0.) then ());
    if (test_win tableau true) then (
      Printf.printf "Black wins\n" ;
      affiche tableau !time_white !time_black !gridx !gridy (-1);
    )
    else if (test_win tableau false) then (
      Printf.printf "White wins\n" ;
      affiche tableau !time_white !time_black !gridx !gridy 1;
    )
    else
      Printf.printf "Draw\n" ;
    flush stdout;
    if (not !referee) && (!wait_close) then
      ignore (Graphics.wait_next_event [Graphics.Button_down]);
    kill first_in first_out fpid sec_in sec_out spid;
    exit(68 )
  with
  | x ->
     Printf.fprintf stderr "Exception:%s\n" (Printexc.to_string x);
     flush stderr;
     kill first_in first_out fpid sec_in sec_out spid;;


         
  

