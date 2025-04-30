// Define timer to exit on fix time instead of fix prof 
//#define TIMER
#define MAXPROF 4

/*
Cours Initiation Ã  l'IA, Sup Aero, JM Alliot
*/
/* Compile with:
gcc -W -Wall -O3 p4_iter_hash_bmove.c
The program uses __attribute__((packed)) to reduce the global size
of hash tables. This might result in slower programs or even
in core dumps. Be Warned and Check!
 */
#define _GNU_SOURCE
#include <stdlib.h>
#include <stdint.h>
#include <stdio.h>
#include <time.h>
#include <string.h>
#include <sys/time.h>
#include <signal.h>
#include <stdbool.h>

#ifndef SIZEX
#define SIZEX 3
#endif
#ifndef SIZEY
#define SIZEY 3
#endif


#define EXIT_ERROR 126
#define MAXV INT16_MAX
#define WIN (MAXV-1)
#define BWIN (WIN-SIZEX*SIZEY*SIZEX*SIZEY)
#define GET_OUT 32768

#ifndef NB_BITS
#if (SIZEX<6)
#define NB_BITS 26
#elif (SIZEX==6)
#define NB_BITS 27
#else
#define NB_BITS 28
#endif
#endif

#define max(a,b) \
   ({ __typeof__ (a) _a = (a); \
       __typeof__ (b) _b = (b); \
     _a > _b ? _a : _b; })

#define min(a,b) \
   ({ __typeof__ (a) _a = (a); \
       __typeof__ (b) _b = (b); \
     _a < _b ? _a : _b; })


/*  handler function for signal 
 */

int get_out = false;
#ifdef TIMER
void handler(int __attribute__ ((unused)) signum) {get_out=true;};
#endif

long int uuid=0;

#define EMPTY 0
#define WHITE 1
#define BLACK -1

struct
__attribute__((packed))
_hash_type 
{
  uint64_t sig;
  int16_t v_inf,v_sup;
  uint8_t bmove;
  uint8_t base;
  uint8_t dist;
};
typedef struct _hash_type hash_type;
#define HASH_SIZE (1<<NB_BITS)
#define HASH_MASK (HASH_SIZE-1)
uint64_t hashesw[SIZEX][SIZEY];
uint64_t hashesb[SIZEX][SIZEY];
uint64_t init_hashv,turn_hashv;
hash_type *hash_v;

uint64_t rand_v()
{
  return
    (((uint64_t)lrand48())<<62) ^
    (((uint64_t)lrand48())<<31) ^
    ((uint64_t)lrand48());
}

void print_board(int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
  int count1 = 0;
  int count2 = 0;
  fprintf(stderr,"-------------\n");
  for (int x=0;x<9;x++){
    fprintf(stderr,"|");
    for (int y=0;y<9;y++) {
      int i = x/3, j = y/3, k = x%3, l = y%3;
      if (tab[i][j][k][l] == 0) fprintf(stderr,".");
      if (tab[i][j][k][l] == 1) fprintf(stderr,"X");
      if (tab[i][j][k][l] == -1) fprintf(stderr,"O");
      count1++;
      if (count1 == 3) {
        count1 = 0; 
        fprintf(stderr,"|");
      }  
    }
    fprintf(stderr,"\n");  
    count2++;
      if (count2 == 3) {
        count2 = 0; 
        fprintf(stderr,"-------------\n");
      }  
  }
}

void init_hash()
{
  int i,j;
  for (i=0;i<SIZEX;i++)
    for (j=0;j<SIZEY;j++) {
      hashesw[i][j]=rand_v();
      hashesb[i][j]=rand_v();
    }
  hash_v=(hash_type *)calloc(HASH_SIZE,sizeof(hash_type));
  if (hash_v==NULL) {fprintf(stderr,"Not enough memory!!!\n");exit(-1);}
  init_hashv=rand_v();
  turn_hashv=rand_v();
}

/*void check_hash(uint64_t hv,int tab[SIZEX][SIZEY])
{
  uint64_t hv2=init_hashv;
  int x,y;
  for (x=0;x<SIZEX;x++)
    for (y=0;y<SIZEY;y++)
      if (tab[x][y]==WHITE) hv2^=hashesw[x][y];
      else if (tab[x][y]==BLACK) hv2^=hashesb[x][y];
  if (hv2!=hv) {
    fprintf(stderr,"%ld %lx %lx\n",uuid,hv,hv2);
    print_board(tab);
    exit(-1);
  }
}
int retrieve_v_hash(uint64_t hv,int dist,int *v_inf,int *v_sup,int *bmove)
{
  int ind=hv&HASH_MASK;

  if (hash_v[ind].sig==hv) {
    if ((hash_v[ind].dist==dist)

	||
	((hash_v[ind].v_inf==hash_v[ind].v_sup)&&(abs(hash_v[ind].v_inf)>=BWIN))

) {
      *v_inf=hash_v[ind].v_inf;
      *v_sup=hash_v[ind].v_sup;
      *bmove=hash_v[ind].bmove;
      return true;
    }
    *bmove=hash_v[ind].bmove;
    return false;
  }
  return false;
}*/

void store_v_hash_both(uint64_t hv,int v,int dist,int base,int move)
{
  int ind = hv&HASH_MASK;

  if ((hash_v[ind].base!=base)||(hash_v[ind].dist<=dist)) {
    hash_v[ind].v_inf=(int16_t)v;
    hash_v[ind].v_sup=(int16_t)v;
    hash_v[ind].sig=hv;
    hash_v[ind].base=(uint8_t)base;
    hash_v[ind].bmove=(uint8_t)move;
    hash_v[ind].dist=(uint8_t)dist;
    };
}

void store_v_hash(uint64_t hv,int alpha,int beta,int g,
		  int dist,int base,int move)
{
  int ind = hv&HASH_MASK;

  if ((hash_v[ind].base!=base)||(hash_v[ind].dist<=dist)) {
    if ((hash_v[ind].sig!=hv) || (hash_v[ind].dist!=dist)) {
      /* Not an update. Have to initialize/reset everything */
      hash_v[ind].v_inf=-MAXV;
      hash_v[ind].v_sup=MAXV;
      hash_v[ind].dist=(uint8_t)dist;
      hash_v[ind].sig=hv;
    }
    hash_v[ind].base=(uint8_t)base;
    hash_v[ind].bmove=(uint8_t)move;
    if ((g>alpha)&&(g<beta))
      {hash_v[ind].v_inf=(int16_t)g;hash_v[ind].v_sup=(int16_t)g;}
    else if (g<=alpha) hash_v[ind].v_sup=(int16_t)g;
    else if (g>=beta) hash_v[ind].v_inf=(int16_t)g;
    };
}

int id_eval[9][3] = {
  {0,1,2}, {0,3,6}, {2,5,8}, {6,7,8},{1,4,7},{3,4,5},{0,4,8},{2,4,6}
};

int eval(int big_sqr[SIZEX][SIZEY]) {
  int countw = 0, countb = 0, res=0, a=0;
  for (int x=0;x<SIZEX;x++) {
    for (int y=0;y<SIZEY;y++) {
      if (big_sqr[x][y]==1) countw++;
      if (big_sqr[x][y]==-1) countb++;
    }
  }

  for (int i=0;i<9;i++) {
    for (int j=0;j<3;j++) {
      int kx = id_eval[i][j]/3, ky =  id_eval[i][j]%3;
      a = a + big_sqr[kx][ky];
    }
    if (a==2) res = res + 5;
    if (a==-2) res = res - 5;
    a=0;
  }

  res = res + countw - countb;

  return res;
}

void play(int xs,int ys,int xb,int yb,int color,
	  int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
  tab[xb][yb][xs][ys]=color;
}
void unplay(int xs,int ys,int xb,int yb,
	  int tab[SIZEX][SIZEY][SIZEX][SIZEY]) {
  tab[xb][yb][xs][ys]=EMPTY;
}

int id_test[9][4][3]={
    {{0,1,2},{0,3,6},{0,4,8},{-1,-1,-1}},
    {{0,1,2},{1,4,7},{-1,-1,-1},{-1,-1,-1}},
    {{0,1,2},{2,5,8},{2,4,6},{-1,-1,-1}},
    {{3,4,5},{0,3,6},{-1,-1,-1},{-1,-1,-1}},
    {{3,4,5},{1,4,7},{0,4,8},{2,4,6}},
    {{3,4,5},{2,5,8},{-1,-1,-1},{-1,-1,-1}},
    {{6,7,8},{0,3,6},{-1,-1,-1},{-1,-1,-1}},
    {{6,7,8},{1,4,7},{-1,-1,-1},{-1,-1,-1}},
    {{6,7,8},{2,5,8},{0,4,8},{-1,-1,-1}},
};

bool ttt(int sqr[SIZEX][SIZEY],int* wcolor, int x, int y)  {
    int c = 3*x + y;
    for (int i=0;i<4;i++) {
        int k0 = id_test[c][i][0];
        if (k0 == -1) return false;
        int k1 = id_test[c][i][1];
        int k2 = id_test[c][i][2];
        int x0 = k0/3, y0 = k0%3;
        int x1 = k1/3, y1 = k1%3;
        int x2 = k2/3, y2 = k2%3;
        if ((sqr[x0][y0] == sqr[x1][y1]) && (sqr[x0][y0] == sqr[x2][y2]) && (sqr[x0][y0] != 0)) {
          if (sqr[x0][y0] == 1) {
            *wcolor = 1 ; }
          else {
            *wcolor = -1;}
          return true;}
    }
    return false;
  }


bool win(int big_sqr[SIZEX][SIZEY], int* wcolor,int old_x,int old_y) {
  return ttt(big_sqr,wcolor,old_x,old_y);
}

void complete(int big_sqr[SIZEX][SIZEY],int* wcolor,int old_x,int old_y) {
      if (big_sqr[old_x][old_y] == 0)  {
        if (*wcolor == WHITE) big_sqr[old_x][old_y] = 1; else big_sqr[old_x][old_y] = -1;
      } 
}



bool full(int sqr[SIZEX][SIZEY]) {
  for (int xs=0;(xs<SIZEX);xs++) {
    for (int ys=0;(ys<SIZEY);ys++) {
      if (sqr[xs][ys]==0) return false;
    }
  }
  return true;
}

void copy(int src[SIZEX][SIZEY], int dst[SIZEX][SIZEY]) {
  for (int x = 0; x <SIZEX; x++)
    for (int y=0; y < SIZEY; y++)
      dst[x][y] = src[x][y];
}

int best_move;
int alpha_beta(int alpha,int beta,int color,int depth,
	       int tab[SIZEX][SIZEY][SIZEX][SIZEY],int big_sqr[SIZEX][SIZEY],int xb, int yb,
	       int maxdepth,int base,uint64_t hv)
{
  int a=alpha,b=beta;
  /* Leaf but not end of game. Return evaluation of the position. */
  if (depth>=maxdepth) return eval(big_sqr);
  
  int g;
  int wcolor;
  if (color==WHITE) g=-MAXV; else g=MAXV;

  int backup[SIZEX][SIZEY];
  copy(big_sqr, backup);
  bool playable_in_xb_yb = !full(tab[xb][yb]);
  
  for (int xB=0; (xB<SIZEX)&&(a<=b); xB++) {
    for (int yB=0; (yB<SIZEY)&&(a<=b); yB++) {
      if (playable_in_xb_yb && (xB!=xb || yB!=yb) && (big_sqr[xb][yb] == 0)) continue;
      for (int xs=0;(xs<SIZEX)&&(a<=b);xs++) {
        for (int ys=0;(ys<SIZEY)&&(a<=b);ys++) {
          if (tab[xB][yB][xs][ys] == 0) {
            play(xs,ys,xB,yB,color,tab);
            if (ttt(tab[xB][yB],&wcolor,xs,ys)) {
              complete(big_sqr,&wcolor,xB,yB);
              if (win(big_sqr,&wcolor,xB,yB)) {
                unplay(xs,ys,xB,yB,tab);
                copy(backup, big_sqr);
                if (color==WHITE) return WIN-depth;
                else return -WIN+depth;
              }
            }
            int v;
            if (color==WHITE) {
              v=alpha_beta(a,b,-color,depth+1,tab,big_sqr,xs,ys,maxdepth,base,hv);
            }
            else {
              v=alpha_beta(a,b,-color,depth+1,tab,big_sqr,xs,ys,maxdepth,base,hv);
            }
            unplay(xs,ys,xB,yB,tab);
            copy(backup, big_sqr);            
          
            if (get_out) return GET_OUT;
          
            if (color==WHITE) {
              if (v>g) {
              //lmove=x;
              if (base==depth) best_move=xs+ys*3+xB*3*3+yB*3*3*3;
              }
              g=max(g,v);
              a=max(a,g);
            }
            else {
              if (v<g) {
              if (base==depth) best_move=xs+ys*3+xB*3*3+yB*3*3*3;
              //lmove=x;
              }
              g=min(g,v);
              b=min(b,g);
            }
          }
        }
      }
    }
  }
  //store_v_hash(hv,alpha,beta,g,maxdepth-depth,base,lmove);
  return g;
  }

int main(int argc,char **argv)
{
  
  int tab[SIZEX][SIZEY][SIZEX][SIZEY];
  int big_sqr[SIZEX][SIZEY];

  for (int i=0;i<SIZEX;i++) {
    for (int j=0;j<SIZEY;j++) {
      for (int k=0;k<SIZEX;k++) {
        for (int l=0;l<SIZEY;l++) {
          tab[i][j][k][l] = 0;
        }
      }
      big_sqr[i][j] = 0;
    }
  }
  
  int maxdepth,base,old_best_move;
  int move_xs=0,move_ys=0;
  int xs = 1, ys = 1, xb, yb;
  int wcolor;
  int ret;
  int count = 0;
  clock_t time,otime;
  double ftime;
  uint64_t hv;
  int player=-1;

#ifdef TIMER
  if (argc!=3) {
    fprintf(stderr,"usage: a.out <color> <time_by_move>\n");
    exit(-1);
  }
#else
  if (argc<2) {
    fprintf(stderr,"usage: a.out <color>\n");
    exit(-1);
  }
#endif
  player = atoi(argv[1]);
  if (player==2) player=-1;
  if ((player!=WHITE)&&(player!=BLACK)) {
    fprintf(stderr,"Color must be -1 or 1 and is %d\n",player);
    exit(-1);
  }
#ifdef TIMER
  double limit_time,timef,timei;
  limit_time=atof(argv[2]);
  struct sigaction sa;
  struct itimerval timer;
  if ((limit_time<1.)||(limit_time>60.0)) {
    fprintf(stderr,"Time must be >=1 and <=60 seconds\n");
    exit(-1);
  }

  timei=(int)limit_time;
  timef=limit_time-timei;
  fprintf(stderr,"timef=%f timei=%f\n",timef,timei);

  bzero(&timer,sizeof(timer));
  bzero(&sa,sizeof(sa));
  sa.sa_handler=handler;
  ret=sigaction(SIGALRM,&sa,NULL);
  if (ret!=0) {
    perror("sigaction:");
    exit(-1);
  }
#endif

  init_hash();

  hv=init_hashv;
  base=0;
  while (true) {
    if (player==1) {
      maxdepth=base;
      otime=clock();
      old_best_move=-1;
      /* Arm timer */
#ifdef TIMER
      timer.it_value.tv_sec=(time_t)timei;
      timer.it_value.tv_usec=(suseconds_t)(1000000.0*timef);
      // Activate timer at your own risks
      // In debug mode it is sometimes a nuisance
      // Sometimes it is easier to set a limit to depth for exiting
      ret=setitimer(ITIMER_REAL,&timer,NULL);
      if (ret!=0) {
	perror("setitimer:");
	exit(-1);
      }
#endif
      do {
        maxdepth++;
        best_move=-1;
        get_out=false;
        fprintf(stderr,"Starting with base=%d maxdepth=%d\n",
              base,maxdepth);
        ret=alpha_beta(-MAXV,MAXV,WHITE,base,tab,big_sqr,xs,ys,maxdepth,base,hv);
        time=clock()-otime;
        ftime=(double)time/(double)CLOCKS_PER_SEC;
        fprintf(stderr,"best_move=%d ret=%d base=%d maxdepth=%d time=%f\n",
              best_move,ret,base,maxdepth,ftime);
        if (ret==GET_OUT) best_move=old_best_move; else old_best_move=best_move;
        if (best_move==-1) {fprintf(stderr,"error best_move\n");exit(EXIT_ERROR);}
      }
#ifndef TIMER
      while (((maxdepth-base)<MAXPROF)&&
	     (maxdepth<(SIZEX*SIZEY*SIZEX*SIZEY-1))&&
	     (ret<BWIN));
#else
      while ((!get_out)&&(ret<BWIN));
      /* Disarm timer */
      timer.it_value.tv_sec=0;
      timer.it_value.tv_usec=0;
      setitimer(ITIMER_REAL,&timer,NULL);
#endif
      // Jouer le coup
      xs=best_move%3;
      ys=((best_move-xs)/3)%3 ;
      xb=((((best_move-xs)/3)-ys)/3)%3 ;
      yb=((((((best_move-xs)/3)-ys)/3)-xb)/3)%3;
      tab[xb][yb][xs][ys] = WHITE;
      if (ttt(tab[xb][yb],&wcolor,xs,ys)) {
          complete(big_sqr,&wcolor,xb,yb);
      }  
      //hv^=hashesw[best_move][first[best_move]];
      fprintf(stderr,"[");
          for (int i=0;i<SIZEX;i++){
            fprintf(stderr,"[");
            for (int j=0;j<SIZEY;j++) {
              fprintf(stderr,"%d, ",big_sqr[i][j]);
            }
            fprintf(stderr,"], ");
          }
      fprintf(stderr,"]\n");
      fprintf(stderr,"My move:%d %d(big square), %d %d(small square)\n",xb,yb,xs,ys);
      print_board(tab);
      printf("%d\n", yb*1000+(2-xb)*100+ys*10+(2-xs));
      fflush(stdout);
      base++;
      if (win(big_sqr,&wcolor,xb,yb)) {fprintf(stderr,"The game is over : you lost !") ; break;}
    }
    player=1;
    while (true) {
      /*if ((xs==1) && (ys==1) && (count<1)) {
        fprintf(stderr,"Your first move :\n");
        int num;
        scanf("%d",&num);
        fprintf(stderr,"First move received %d\n:",num);
        int x1= num/1000;
        int y1= (num%1000)/100;
        int x2 = (num% 100)/ 10;
        int y2 =  num%  10;
        
        move_xs=2-y2;
        move_ys=x2;
        tab[2-y1][x1][move_xs][move_ys] = WHITE;
      }*/
      count++;
      fprintf(stderr,"Count=%d\n:",count);
      /*if (full(tab[xs][ys])) {
          fprintf(stderr,"The square is full, choose a new square to play :");
          int num;
          scanf("%d",&num);
          int x1= num/1000;
          int y1= (num%1000)/100;
          xs    = (num% 100)/ 10;
          ys    =  num%  10;
      }
      if (big_sqr[xs][ys] != 0) {
          fprintf(stderr,"The square is already won, choose a new square to play :");
          int num;
          scanf("%d",&num);
          int x1= num/1000;
          int y1= (num%1000)/100;
          xs    = (num% 100)/ 10;
          ys    =  num%  10;
      } */
      //if (count != 1) {
        fprintf(stderr,"Your move :\n");
        int num;
        scanf("%d",&num);
        fprintf(stderr,"Move received by program :%d\n",num);
        int x1  =  num/1000;
        int y1  = (num%1000)/100;
        int x2 = (num% 100)/ 10;
        int y2 =  num%  10;
        move_xs=2-y2;
        move_ys=x2;
        fprintf(stderr,"move_xs:%d move_ys:%d\n",move_xs,move_ys);
        tab[2-y1][x1][move_xs][move_ys] = BLACK;
      //}
      /*while (true) {
        if (tab[xs][ys][move_xs][move_ys] == 0) {tab[xs][ys][move_xs][move_ys] = BLACK; break;}
        fprintf(stderr,"The play is not possible ! Choose a new move :");
        int num;
        scanf("%d",&num);
        int x1  =  num/1000;
        int y1  = (num%1000)/100;
        move_xs = (num% 100)/ 10;
        move_ys =  num%  10;
      }*/
      if (ttt(tab[2-y1][x1],&wcolor,move_xs,move_ys)) {
          complete(big_sqr,&wcolor,xs,ys);
      }  
      fprintf(stderr,"[");
      for (int i=0;i<SIZEX;i++){
        fprintf(stderr,"[");
        for (int j=0;j<SIZEY;j++) {
          fprintf(stderr,"%d, ",big_sqr[i][j]);
        }
        fprintf(stderr,"], ");
      }
      fprintf(stderr,"]\n");
	      // hv^=hashesb[move][first[move]];
	      base++;
	      break;
    }
    
    print_board(tab);
    if (win(big_sqr,&wcolor,xs,ys)) {fprintf(stderr,"The game is over : you won !"); break;}
    xs = move_xs;
    ys = move_ys;
  }
  exit(0);
}

